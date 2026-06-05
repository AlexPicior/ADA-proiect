Place TLS certificate files in this folder for the HTTPS gateway.

Required files:
- cert.pem
- key.pem

Example self-signed certificate generation (OpenSSL):
openssl req -x509 -nodes -days 365 -newkey rsa:2048 -keyout key.pem -out cert.pem -subj "/CN=localhost"
