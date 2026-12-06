import importlib.util
import json
from pathlib import Path
import unittest

SPEC=importlib.util.spec_from_file_location('final_verification',Path(__file__).parents[1]/'scripts/final_verification.py')
f=importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(f)


class FinalVerificationTest(unittest.TestCase):
    def test_provider_preserves_original_route_arithmetic_and_payload(self):
        for points in [[[99.0,18.7],[100.5,13.7]],[[99.0,18.7],[99.1,18.5],[100.6,13.8],[100.5,13.7]]]:
            count=len(points)
            distance=100000 if count==2 else 105000
            fractions=[1] if count==2 else [.1,.5,.4]
            original={'code':'Ok','data_version':'SYNTHETIC_PHASE8_NOT_OSRM','waypoints':[{'location':p} for p in points],
                'routes':[{'distance':distance,'duration':distance*.06,'legs':[{'distance':distance*x,'duration':distance*.06*x} for x in fractions],
                'geometry':{'type':'LineString','coordinates':points}}]}
            self.assertEqual(f.provider_body(points),json.dumps(original,separators=(',',':')).encode())
            route=json.loads(f.provider_body(points))['routes'][0]
            self.assertEqual(sum(x['distance'] for x in route['legs']),route['distance'])
            self.assertEqual(sum(x['duration'] for x in route['legs']),route['duration'])

    def test_observation_deltas_retain_errors_and_new_counter_keys(self):
        self.assertEqual(f.difference({'attempts':2000,'write_errors':1},{'attempts':0}),{'attempts':2000,'write_errors':1})

    def test_original_protocol_is_not_changed_to_keepalive(self):
        self.assertEqual(f.ObservedProvider.protocol_version,'HTTP/1.0')
