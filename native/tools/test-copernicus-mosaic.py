import importlib.util
from pathlib import Path
import unittest
import numpy as np

root=Path(__file__).parent
spec=importlib.util.spec_from_file_location("mosaic",root/"fetch-copernicus-mosaic.py")
m=importlib.util.module_from_spec(spec)
spec.loader.exec_module(m)

class NativeStitchTest(unittest.TestCase):
    def test_adjacent_strips_preserve_every_post(self):
        a = ([0.,1.],[3.,2.],[[3.,4.],[5.,6.]])
        b = ([0.,1.],[1.,0.],[[7.,8.],[9.,10.]])
        x,y,grid=m.stitch_verified_posts([b,a],1.,1.)
        np.testing.assert_array_equal(x,[0.,1.])
        np.testing.assert_array_equal(y,[3.,2.,1.,0.])
        np.testing.assert_array_equal(grid,[[3.,4.],[5.,6.],[7.,8.],[9.,10.]])
    def test_reject_missing_or_disagreeing_post_without_resampling(self):
        a = ([0.,1.],[3.,2.],[[3.,4.],[5.,6.]])
        with self.assertRaisesRegex(AssertionError,"uncovered post"):
            m.stitch_verified_posts([a,([0.,1.],[0.],[[7.,8.]])],1.,1.)
        with self.assertRaisesRegex(AssertionError,"disagree"):
            m.stitch_verified_posts([a,([0.,1.],[2.,1.],[[5.,60.],[7.,8.]])],1.,1.)
    def test_reject_fractional_grid_shift(self):
        a = ([0.,1.],[3.,2.],[[3.,4.],[5.,6.]])
        with self.assertRaisesRegex(AssertionError,"lattice"):
            m.stitch_verified_posts([a,([0.5,1.5],[1.],[[7.,8.]])],1.,1.)

if __name__=="__main__":
    unittest.main()
