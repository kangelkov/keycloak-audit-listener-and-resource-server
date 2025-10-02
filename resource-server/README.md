## How to test it:
```bash
curl -s -X POST http://localhost:8080/api/pincode \
  -H 'Content-Type: application/json' \
  -d '{"pincode":"1234"}' -i

# Get all
curl -s http://localhost:8080/api/pincode | jq

# Count
curl -s http://localhost:8080/api/pincode/count

# Get by id (replace {id})
curl -s http://localhost:8080/api/pincode/1

# Update
curl -s -X PUT http://localhost:8080/api/pincode/1 \
  -H 'Content-Type: application/json' \
  -d '{"pincode":"5678"}' | jq

# Search
curl -s 'http://localhost:8080/api/pincode/search?query=56' | jq

# Delete
curl -s -X DELETE http://localhost:8080/api/pincode/1 -i
```

## Security check for `/hello/user/`
```bash
TOKEN=$(curl -s -X POST \
  'https://demo.point-iam.com/auth/realms/interview/protocol/openid-connect/token' \
  -H 'Content-Type: application/x-www-form-urlencoded' \
  -d 'grant_type=password&client_id=test-client&username=user&password=user' \
  | jq -r '.access_token')

echo "$TOKEN" | head -c 32 && echo
```

Call public vs secured endpoints
```bash
# Public
curl -s http://localhost:8080/hello/all
# -> expect- Hello All

# Secured (no token)
curl -i -s http://localhost:8080/hello/user | head -n 1
# -> should return HTTP/1.1 401 Unauthorized

# Secured (with Bearer)
curl -s http://localhost:8080/hello/user -H "Authorization: Bearer $TOKEN"
# -> should return Hello User
```