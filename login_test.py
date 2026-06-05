import json
import urllib.request
import urllib.error
import sys

body = json.dumps({'email': 'admin', 'password': 'admin'}).encode('utf-8')
req = urllib.request.Request(
    'http://localhost:8080/api/users/login',
    data=body,
    headers={'Content-Type': 'application/json'}
)

try:
    with urllib.request.urlopen(req) as resp:
        print(resp.read().decode('utf-8'))
except urllib.error.HTTPError as err:
    print('HTTP', err.code)
    print(err.read().decode('utf-8'))
