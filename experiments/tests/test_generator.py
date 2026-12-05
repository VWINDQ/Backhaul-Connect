import importlib.util
from pathlib import Path
import tempfile
import unittest
S=importlib.util.spec_from_file_location('gen',Path(__file__).parents[1]/'scripts/generate.py'); g=importlib.util.module_from_spec(S); S.loader.exec_module(g)

class GeneratorTest(unittest.TestCase):
    def test_same_seed_identical_bytes(self):
        with tempfile.TemporaryDirectory() as a, tempfile.TemporaryDirectory() as b:
            g.realize('SMALL',1001,20,50,Path(a)); g.realize('SMALL',1001,20,50,Path(b))
            for p in (Path(a)/'SMALL-1001').iterdir(): self.assertEqual(p.read_bytes(),(Path(b)/'SMALL-1001'/p.name).read_bytes())
    def test_realizations_are_distinct_and_valid(self):
        with tempfile.TemporaryDirectory() as d:
            g.generate(Path(d)); self.assertTrue(g.validate(Path(d))['valid'])
    def test_refuses_overwrite(self):
        with tempfile.TemporaryDirectory() as d:
            g.realize('SMALL',1001,20,50,Path(d))
            with self.assertRaises(FileExistsError): g.realize('SMALL',1001,20,50,Path(d))
