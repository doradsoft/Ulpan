# Writes the script that aws.yaml runs on the server to a file, so that it can be tested.
# Usage: extract_install.py aws.yaml install.sh
import sys, yaml
class L(yaml.SafeLoader): pass
L.add_multi_constructor('!', lambda l, s, n: l.construct_scalar(n) if isinstance(n, yaml.ScalarNode) else None)
d = yaml.load(open(sys.argv[1], encoding='utf8'), L)
c = d['Resources']['DeployDocument']['Properties']['Content']
open(sys.argv[2], 'w', encoding='utf8', newline='\n').write(c['mainSteps'][0]['inputs']['runCommand'][0])
