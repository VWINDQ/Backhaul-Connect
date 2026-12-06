# Phase 9.0 — actual deployment readiness (2026-12-06)

Baselinebe561e3 is exactorigin/main, includesmergedPR10; mainBackendActions47621030434completed/success/attempt1 independentlychecked. Dedicatedfeature/phase9-deployment; Phase0–8approved scopedMVP,Phase9authorized,Phase10notauthorized. No publicdeployment yet.

Actual environment:AppleSiliconARM64/macOS27.2.1,JavaTemurin21.0.13.1+2/MavenWrapper3.10.2/Boot4.1.3,Node26.0.0/npm11.12.1/Python3.13.7,Docker29.7.2/Compose5.4.0/buildx0.36.1; DockerVM8319504384bytes/10CPUs,hostdisk235GiBfree. ExistingseparatePhase7syntheticMySQL13327 remainsuntouched. NoOCI/AWS/GCloud/Azure/CloudflareCLI/config credentials orSSHconfigavailable; owner confirms no cloud/serveraccount. No cloudaccess claimed, budget0THB,actualcloudspend0THB.

Runtime inventory:backend executablebackend-0.0.1.jar;frontendproductiondist;MySQL8.4.13.1/FlywayV1–V4; onebackend8080,proxy8080/8443internal,MySQL3306private. All42APIoperations remainunder/api/v1,sessioncookieHttpOnly/SameSiteLax/30min,secureflagBACKHAUL_COOKIE_SECURE;HMACsecretbase64>=32randombytes;trustedopt-inAdminBootstrap neverresets existingadmin. HealthGET/api/v1/healthminimalpublicUP;Swagger/api-docsauthenticated. Frontendrelative same-originAPI/single-flightCSRF preserved. Runtimequote/baseline/allocationrequirements unchanged.

Validated configuration metadata from installedBoot4.1.3jars confirmsnativeforwardheaders,TomcatremoteIP/protocol/host/portandinternal-proxyproperties, separateFlywayuser/password. ExistingAuthRateLimitFilterusesgetRemoteAddr:requireknownproxyIPonly,overwriteuntrustedheaders andmeasureactualper-clientquotas. Never solvebyraisingquotasortrustingallprivatehops.

Imagechoicesareofficialmulti-architectureOCIindexesrecordedindeployment/config/images.json:Temurin21.0.13.1+2build/runtime,Node26.0.0matchinglocalfrontendbuild,Caddy2.11.9lateststableconfirmedupstream,MySQLexistingpinneddigest. No Maven/Java/Boot/frontenddependencychange. ARM64localruntimeplanned;AMD64build/runtimeevidence mustbeseparatelyreportedwhenexecuted.

9.0PASSforinventory/baseline;9.1hostingselectionexternalprerequisitespending. Continueunblockedlocalcontainerpreparation. Authoritative deployment evidencegoesunderthisfolder;historicalPhase8filesretainacceptedrisk/UNCONFIRMED/notFIXED,NFR03local-only,NFR20WAIVED/humans0,unsuccessfulJFR. No application/source/API/schemachangeauthorizedfromreadinessalone.
