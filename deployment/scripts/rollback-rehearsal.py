#!/usr/bin/env python3
"""Switch two compatible immutable deployment image variants and return; never change/delete DB data."""
import importlib.util
import json
from common import DEFAULT_ENV,ROOT,WORK,compose,read_env,report,run,safe_failure

def main():
    previous=None
    try:
        values=read_env();previous=values['BACKHAUL_BACKEND_IMAGE'];original=DEFAULT_ENV.read_text()
        spec=importlib.util.spec_from_file_location('backup',ROOT/'deployment/scripts/backup.py');backup=importlib.util.module_from_spec(spec);spec.loader.exec_module(backup)
        before=backup.snapshot(DEFAULT_ENV)
        info=json.loads(run(['docker','image','inspect',previous]).stdout)[0]
        source=info['Config']['Labels']['org.opencontainers.image.revision']
        # Build context inputs to this backend image must match the already-tested image's source.
        affected=['backend','scripts/backend.py','scripts/bootstrap-maven.py','deployment/docker/backend.Dockerfile','deployment/docker/DeploymentHealthcheck.java','deployment/docker/backend-entrypoint.sh','deployment/config/application-deployment.yaml']
        if run(['git','diff',source,'--',*affected]).stdout:raise ValueError('Backend image inputs differ; review compatibility before rehearsal')
        command=['docker','build','--progress=plain','--build-arg','RELEASE_SHA='+source,'--build-arg','RELEASE_VARIANT=rollback-rehearsal',
            '-f','deployment/docker/backend.Dockerfile','-t','backhaul/backend:phase9-rollback-rehearsal','.']
        result=run(command);(WORK/'rollback-build.log').write_text(result.stdout+result.stderr)
        candidate=json.loads(run(['docker','image','inspect','backhaul/backend:phase9-rollback-rehearsal']).stdout)[0]['Id']
        assert candidate!=info['Id']
        jar_hashes=[]
        for image in [previous,candidate]:jar_hashes.append(run(['docker','run','--rm','--network','none','--read-only','--cap-drop','ALL','--entrypoint','sha256sum',image,'/app/backend.jar']).stdout.split()[0])
        assert jar_hashes[0]==jar_hashes[1]
        stages=[]
        smoke_spec=importlib.util.spec_from_file_location('security_smoke',ROOT/'deployment/scripts/security-smoke.py')
        smoke=importlib.util.module_from_spec(smoke_spec);smoke_spec.loader.exec_module(smoke)
        accounts=smoke.accounts()
        for label,image in [('candidate',candidate),('rollback',previous)]:
            actor=smoke.Client();actor.login(accounts['BACKHAUL_DEMO_CARRIER_EMAIL'],accounts['BACKHAUL_DEMO_CARRIER_PASSWORD'])
            assert actor.call('/api/v1/me')[0]==200
            DEFAULT_ENV.write_text('\n'.join('BACKHAUL_BACKEND_IMAGE='+image if line.startswith('BACKHAUL_BACKEND_IMAGE=') else line for line in original.splitlines())+'\n');DEFAULT_ENV.chmod(0o600)
            run(compose()+['up','-d','--wait','backend'])
            identifier=run(compose()+['ps','-q','backend']).stdout.strip()
            state=json.loads(run(['docker','inspect',identifier]).stdout)[0]
            assert state['Image']==image and state['State']['Health']['Status']=='healthy'
            assert actor.call('/api/v1/me')[0]==401
            assert backup.snapshot(DEFAULT_ENV)==before
            stages.append({'stage':label,'actual_image_id':state['Image'],'health':'healthy','database_counts_history_unchanged':True,'old_authenticated_session_after_restart':401})
        DEFAULT_ENV.write_text(original);DEFAULT_ENV.chmod(0o600)
        report('rollback-rehearsal.json',{'status':'PASS','previous_image_id':info['Id'],'candidate_image_id':candidate,'identical_application_jar_sha256':jar_hashes[0],
            'stages':stages,'database_restore_performed':False,'volume_deletion':False,'sessions':'Backend recreation logs sessions out; fresh authentication required',
            'scope':'Compatible deployment-label variants with identical approved application/schema; not proof for future incompatible migrations'})
        print('Immutable candidate-to-previous application rollback rehearsal PASS; database retained')
    except Exception as error:
        # Keep actual failed state/evidence for inspection; never overwrite a database or hide a failed release.
        safe_failure('Rollback rehearsal',error)

if __name__=='__main__':main()
