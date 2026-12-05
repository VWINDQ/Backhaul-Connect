import importlib.util
from pathlib import Path
import tempfile
import unittest
import numpy as np
S=importlib.util.spec_from_file_location('analysis',Path(__file__).parents[1]/'scripts/analyze.py');a=importlib.util.module_from_spec(S);S.loader.exec_module(a)
class AnalysisTest(unittest.TestCase):
    def test_missing_values_not_zero(self):
        d=a.describe([np.nan,-10,0,10]);self.assertEqual(d['n'],3);self.assertEqual(d['min'],-10);self.assertEqual(d['mean'],0)
    def test_no_observation_stays_missing(self):
        d=a.describe([np.nan]);self.assertEqual(d['n'],0);self.assertIsNone(d['mean']);self.assertEqual(d['seed_mean_ci95'],[None,None])
    def test_seed_bootstrap_is_repeatable(self):
        self.assertEqual(a.ci([1,2,3,4]),a.ci([1,2,3,4]))
