import json
import urllib.request
import urllib.error

BASE = 'http://localhost:8080'


def request(path, token=None, method='GET', body=None):
    headers = {'Content-Type': 'application/json'}
    if token:
        headers['Authorization'] = f'Bearer {token}'
    data = None
    if body is not None:
        data = json.dumps(body).encode('utf-8')
    req = urllib.request.Request(f'{BASE}{path}', data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req) as resp:
            content = resp.read().decode('utf-8')
            return resp.status, content
    except urllib.error.HTTPError as err:
        return err.code, err.read().decode('utf-8')


def login(email, password):
    status, content = request('/api/users/login', body={'email': email, 'password': password}, method='POST')
    if status != 200:
        print('Login failed', email, status, content)
        raise SystemExit(1)
    return json.loads(content)


admin = login('admin', 'admin')
user = login('user', 'user')
print('Admin login:', admin['role'], 'token ok')
print('User login:', user['role'], 'token ok')
print('Admin GET parking spots:', request('/api/parking-spots', token=admin['token']))
print('User GET parking spots:', request('/api/parking-spots', token=user['token']))
print('User list reservations:', request(f'/api/reservations?userId={user["id"]}', token=user['token']))
print('User create reservation status:', request('/api/reservations', token=user['token'], method='POST', body={'parkingSpotId': 1, 'startTime': '2026-06-05T20:00:00', 'endTime': '2026-06-05T21:00:00'}))
print('User create parking spot (should fail):', request('/api/parking-spots', token=user['token'], method='POST', body={'spotId': 'P99', 'zone': 'Z', 'latitude': 0.0, 'longitude': 0.0, 'capacity': 5, 'availableCount': 5, 'hourlyRate': 10.0}))
print('No token reservations access:', request(f'/api/reservations?userId={user["id"]}'))
