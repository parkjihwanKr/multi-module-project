# MemeCommerce OpenAPI

Static Swagger UI for testing deployed API Gateway endpoints.

## Open locally

From the repository root:

```bash
python -m http.server 8088 --directory docs/openapi
```

Then open:

```text
http://localhost:8088
```

## Configure target API

Use the server selector in Swagger UI:

- `https://api.dev.baegobiseu.com`
- `https://api.baegobiseu.com`

For cookie-based auth flows, test in the same browser session where the
`sessionId` cookie is available for the selected domain.
