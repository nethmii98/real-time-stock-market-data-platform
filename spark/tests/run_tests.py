import os
import unittest


suite = unittest.defaultTestLoader.discover(os.path.dirname(__file__))
result = unittest.TextTestRunner(verbosity=2).run(suite)
if not result.wasSuccessful():
    raise SystemExit(1)
