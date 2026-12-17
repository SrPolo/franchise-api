# Franchise API

API REST en Spring Boot para administrar franquicias, sucursales y productos, con persistencia en MongoDB.

**Despliegue actual:** la instancia de demostración corre en **AWS EC2** con base de datos en **MongoDB Atlas**. El empaquetado Docker no está atado a ese proveedor: puedes desplegar la misma imagen en cualquier host con Docker y una URI de MongoDB.

### Demo en la nube (para probar)

Base URL (incluye el puerto **8080**):

```text
http://ec2-100-51-74-204.compute-1.amazonaws.com:8080
```

Ejemplo:

```bash
curl -s -X POST http://ec2-100-51-74-204.compute-1.amazonaws.com:8080/api/franchises \
  -H "Content-Type: application/json" \
  -d "{\"name\":\"Polo Café\"}"
```

El resto de operaciones usa la misma base; ver [Endpoints](#endpoints) (cambia `localhost:8080` por esa URL).

## Requisitos

- **Opción A (Maven):** Java 21, Maven 3.9+ y MongoDB escuchando en `localhost:27017`.
- **Opción B (Docker):** Docker y Docker Compose. No hace falta instalar Java ni Mongo a mano.

## Arranque local

### Con Maven (Mongo en el host)

1. Arranca MongoDB en `localhost:27017` (instalación local o solo el servicio `mongo` de Compose).
2. Desde la raíz del proyecto:

```bash
mvn spring-boot:run
```

La API queda en [http://localhost:8080](http://localhost:8080). Por defecto usa `mongodb://localhost:27017/franchise-api`.

### Con Docker Compose (API + Mongo)

```bash
docker compose up -d --build
```

- API: [http://localhost:8080](http://localhost:8080)
- Mongo: `localhost:27017`

Para ver logs: `docker compose logs -f api`.  
Para detener: `docker compose down`.

## Variables de entorno

| Variable | Descripción | Valor por defecto |
| --- | --- | --- |
| `MONGODB_URI` | URI de conexión a MongoDB | `mongodb://localhost:27017/franchise-api` |

Ejemplo en `.env.example`. Copia a `.env` solo si necesitas otra URI; `.env` no se versiona.

- **Local (Compose):** la API recibe `MONGODB_URI=mongodb://mongo:27017/franchise-api`.
- **Despliegue:** la API lee `MONGODB_URI` desde `.env` (MongoDB gestionado o propio).

## Despliegue con Docker

`docker-compose.prod.yml` levanta solo la API. La base de datos la defines tú con `MONGODB_URI` (Atlas, otro cloud o un Mongo propio).

Requisitos en el servidor: Docker, Compose v2 y, si Compose es reciente, Buildx ≥ 0.17.

```bash
git clone https://github.com/SrPolo/franchise-api
cd franchise-api
cp .env.example .env
# Edita .env y pon la URI real de MongoDB
nano .env

docker compose -f docker-compose.prod.yml up -d --build
docker compose -f docker-compose.prod.yml logs -f api
```

Comprueba (cambia host/IP):

```bash
curl -s -X POST http://HOST:8080/api/franchises \
  -H "Content-Type: application/json" \
  -d "{\"name\":\"Polo Café\"}"
```

Para detener: `docker compose -f docker-compose.prod.yml down`.

Si el proveedor de Mongo filtra por IP, permite la IP de salida del servidor donde corre la API.

## Endpoints

Base: `http://localhost:8080/api/franchises`

| Método | Ruta | Descripción |
| --- | --- | --- |
| `GET` | `/api/franchises` | Listar franquicias (id, name, sucursales id+name) |
| `POST` | `/api/franchises` | Crear franquicia |
| `GET` | `/api/franchises/{franchiseId}/branches` | Listar sucursales con productos y stock |
| `POST` | `/api/franchises/{franchiseId}/branches` | Agregar sucursal |
| `POST` | `/api/franchises/{franchiseId}/branches/{branchId}/products` | Agregar producto |
| `DELETE` | `/api/franchises/{franchiseId}/branches/{branchId}/products/{productId}` | Eliminar producto |
| `PATCH` | `/api/franchises/{franchiseId}/branches/{branchId}/products/{productId}/stock` | Modificar stock |
| `GET` | `/api/franchises/{franchiseId}/top-stock-products` | Mayor stock por sucursal |
| `PATCH` | `/api/franchises/{franchiseId}` | Renombrar franquicia |
| `PATCH` | `/api/franchises/{franchiseId}/branches/{branchId}` | Renombrar sucursal |
| `PATCH` | `/api/franchises/{franchiseId}/branches/{branchId}/products/{productId}` | Renombrar producto |

### Ejemplos con curl

```bash
# Listar franquicias
curl -s http://localhost:8080/api/franchises

# Crear franquicia
curl -s -X POST http://localhost:8080/api/franchises \
  -H "Content-Type: application/json" \
  -d "{\"name\":\"Polo Café\"}"

# Listar sucursales de una franquicia (con productos y stock)
curl -s http://localhost:8080/api/franchises/FRANCHISE_ID/branches

# Agregar sucursal (reemplaza FRANCHISE_ID)
curl -s -X POST http://localhost:8080/api/franchises/FRANCHISE_ID/branches \
  -H "Content-Type: application/json" \
  -d "{\"name\":\"Centro\"}"

# Agregar producto (reemplaza FRANCHISE_ID y BRANCH_ID)
curl -s -X POST http://localhost:8080/api/franchises/FRANCHISE_ID/branches/BRANCH_ID/products \
  -H "Content-Type: application/json" \
  -d "{\"name\":\"Café\",\"stock\":40}"

# Modificar stock
curl -s -X PATCH http://localhost:8080/api/franchises/FRANCHISE_ID/branches/BRANCH_ID/products/PRODUCT_ID/stock \
  -H "Content-Type: application/json" \
  -d "{\"stock\":25}"

# Renombrar producto
curl -s -X PATCH http://localhost:8080/api/franchises/FRANCHISE_ID/branches/BRANCH_ID/products/PRODUCT_ID \
  -H "Content-Type: application/json" \
  -d "{\"name\":\"Café espresso\"}"

# Renombrar sucursal
curl -s -X PATCH http://localhost:8080/api/franchises/FRANCHISE_ID/branches/BRANCH_ID \
  -H "Content-Type: application/json" \
  -d "{\"name\":\"Norte\"}"

# Renombrar franquicia
curl -s -X PATCH http://localhost:8080/api/franchises/FRANCHISE_ID \
  -H "Content-Type: application/json" \
  -d "{\"name\":\"Polo Café Plus\"}"

# Producto con más stock por sucursal
curl -s http://localhost:8080/api/franchises/FRANCHISE_ID/top-stock-products

# Eliminar producto
curl -s -o /dev/null -w "%{http_code}" -X DELETE \
  http://localhost:8080/api/franchises/FRANCHISE_ID/branches/BRANCH_ID/products/PRODUCT_ID
```

Códigos habituales: `201` alta, `200` consulta/actualización, `204` borrado, `400` body inválido, `404` no encontrado, `409` nombre duplicado.

## Pruebas

```bash
./mvnw test
```
