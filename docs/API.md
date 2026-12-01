# Documentación de la API — TechStore

| | |
|---|---|
| **Versión del documento** | 1.0 |
| **URL de la API** | `http://localhost:8080/api/v1` |
| **URL de Swagger** | `http://localhost:8080/swagger-ui/index.html` |
| **Tipo de API** | Pública y privada (según el endpoint) |
| **Autenticación** | JWT en el header `Authorization: Bearer <token>` |
| **Formato** | JSON |

Formato basado en el Anexo 3 de la evaluación. La columna **Responsable** indica quién implementa
cada endpoint pendiente.

## Autenticación — `/api/v1/auth`

| Método | Ruta | Descripción | Datos de entrada | Autenticación | Roles | Respuestas | Observaciones |
|---|---|---|---|---|---|---|---|
| POST | `/api/v1/auth/registro` | Registra un usuario con rol CLIENTE y devuelve su token | `{nombre, email, password}` y, opcionales, `{run, apellidos, region, comuna, direccion}` | No | Público | 201 Creado, 400 Datos inválidos, 409 Email ya registrado | La contraseña se guarda cifrada (BCrypt) y debe tener 6 caracteres o más |
| POST | `/api/v1/auth/login` | Inicia sesión y devuelve un token JWT | `{email, password}` | No | Público | 200 Éxito, 400 Datos inválidos, 401 Credenciales inválidas | Mismo mensaje de error si el email no existe o la clave es incorrecta |
| GET | `/api/v1/auth/yo` | Devuelve el correo y los roles del usuario del token | — | Sí | Cualquier rol | 200 Éxito, 401 Sin token o token inválido | Útil para verificar la sesión |
| POST | `/api/v1/auth/refresh` | Renueva el token de un usuario con sesión vigente | — | Sí | Cualquier rol | 200 Éxito, 401 Sin token, inválido o vencido | Devuelve `{token, nombre, email, rol}`; un token vencido no se puede renovar |

## Categorías — `/api/v1/categorias`

| Método | Ruta | Descripción | Datos de entrada | Autenticación | Roles | Respuestas | Observaciones |
|---|---|---|---|---|---|---|---|
| GET | `/api/v1/categorias` | Lista todas las categorías | — | No | Público | 200 Éxito | Catálogo de la tienda |
| GET | `/api/v1/categorias/{id}` | Detalle de una categoría | — | No | Público | 200 Éxito, 404 No encontrada | |
| POST | `/api/v1/categorias` | Crea una categoría | `{nombre}` | Sí | ADMIN | 201 Creado, 400 Datos inválidos, 401, 403 | `nombre` obligatorio |
| PUT | `/api/v1/categorias/{id}` | Actualiza una categoría | `{nombre}` | Sí | ADMIN | 200 Éxito, 400, 401, 403, 404 | |
| DELETE | `/api/v1/categorias/{id}` | Elimina una categoría | — | Sí | ADMIN | 204 Sin contenido, 401, 403, 404, 409 En uso | 409 cuando la categoría tiene productos |

## Productos — `/api/v1/productos`

| Método | Ruta | Descripción | Datos de entrada | Autenticación | Roles | Respuestas | Observaciones |
|---|---|---|---|---|---|---|---|
| GET | `/api/v1/productos` | Lista todos los productos | — | No | Público | 200 Éxito | Incluye su categoría |
| GET | `/api/v1/productos/{id}` | Detalle de un producto | — | No | Público | 200 Éxito, 404 No encontrado | |
| POST | `/api/v1/productos` | Crea un producto | `{codigo, nombre, precio, stock, categoria: {id}, descripcion, imagen, stockCritico, oferta, precioOferta}` | Sí | ADMIN | 201 Creado, 400 Datos inválidos, 401, 403, 404 Categoría inexistente, 409 Código repetido | `codigo` obligatorio y único; `precio` mayor a 0; `stock` mayor o igual a 0; en oferta, `precioOferta` mayor a 0 y menor que `precio` |
| PUT | `/api/v1/productos/{id}` | Actualiza un producto | `{codigo, nombre, precio, stock, categoria: {id}, descripcion, imagen, stockCritico, oferta, precioOferta}` | Sí | ADMIN | 200 Éxito, 400, 401, 403, 404, 409 Código repetido | Mismas reglas que al crear |
| DELETE | `/api/v1/productos/{id}` | Elimina un producto | — | Sí | ADMIN | 204 Sin contenido, 401, 403, 404 | |

## Usuarios - `/api/v1/usuarios`

| Método | Ruta | Descripción | Datos de entrada | Autenticación | Roles | Respuestas | Observaciones |
|---|---|---|---|---|---|---|---|
| GET | `/api/v1/usuarios` | Lista todos los usuarios | - | Sí | ADMIN | 200, 401, 403 | No devuelve contraseñas |
| GET | `/api/v1/usuarios/{id}` | Busca un usuario por ID | - | Sí | ADMIN | 200, 401, 403, 404 | Devuelve UsuarioResponse |
| POST | `/api/v1/usuarios` | Crea un usuario | UsuarioRequest | Sí | ADMIN | 201, 400, 401, 403, 409 | Permite crear usuarios y asignar roles |
| PUT | `/api/v1/usuarios/{id}` | Actualiza datos y rol | UsuarioRequest | Sí | ADMIN | 200, 400, 401, 403, 404, 409 | Contraseña opcional |
| DELETE | `/api/v1/usuarios/{id}` | Elimina un usuario | - | Sí | ADMIN | 204, 401, 403, 404, 409 | No permite eliminar la propia cuenta |

### Datos de entrada: UsuarioRequest

Ejemplo para crear un vendedor:

```json
{
  "nombre": "Vendedor de prueba",
  "email": "vendedor-prueba@example.test",
  "password": "ClaveEjemplo123",
  "rol": "VENDEDOR",
  "run": null,
  "apellidos": null,
  "region": null,
  "comuna": null,
  "direccion": null
}
```

### Datos de salida: UsuarioResponse

```json
{
  "id": 10,
  "nombre": "Vendedor de prueba",
  "email": "vendedor-prueba@example.test",
  "rol": "VENDEDOR",
  "run": null,
  "apellidos": null,
  "region": null,
  "comuna": null,
  "direccion": null
}
```

### Reglas de negocio y seguridad

- Todos los endpoints requieren un JWT válido y rol ADMIN.
- Los roles disponibles son ADMIN, VENDEDOR y CLIENTE.
- El nombre, email y rol son obligatorios.
- El email debe tener un formato válido y ser único.
- La contraseña es obligatoria al crear un usuario.
- La contraseña debe tener al menos 6 caracteres y no superar 72 bytes en UTF-8.
- Las contraseñas se almacenan mediante hash BCrypt.
- Las respuestas nunca incluyen la contraseña ni su hash.
- Al actualizar, omitir la contraseña conserva el hash existente.
- PUT actualiza los datos completos del usuario.
- Los datos de contacto son opcionales.
- El administrador no puede eliminar su propia cuenta ni quitarse su propio rol ADMIN.
- VENDEDOR y CLIENTE reciben HTTP 403 al intentar acceder al módulo.
- Las solicitudes sin token válido reciben HTTP 401.

### Verificación y testing

| Herramienta | Resultado |
|---|---|
| UsuarioServiceTest (JUnit y Mockito) | 13 pruebas aprobadas |
| ApiUsuariosTest (MockMvc y H2) | 12 pruebas aprobadas |
| Suite completa del backend | 63 pruebas aprobadas |
| Postman Collection Runner | 14 solicitudes y 26 validaciones aprobadas |
| MySQL | CRUD y persistencia verificados |
| Swagger UI | Cinco operaciones CRUD disponibles |

Los resultados corresponden a las pruebas locales del módulo realizadas el 1 de diciembre de 2026.

## Endpoints pendientes

| Método | Ruta | Descripción | Roles | Responsable |
|---|---|---|---|---|
| GET | `/api/v1/boletas`, `/api/v1/boletas/{id}` | Lista y detalle de órdenes | ADMIN, VENDEDOR | Víctor |
| POST | `/api/v1/boletas` | Crea una orden (compra) y descuenta stock | CLIENTE, ADMIN | Víctor |

## Códigos de respuesta

| Código | Significado |
|---|---|
| 200 | Éxito |
| 201 | Creado |
| 204 | Éxito sin contenido |
| 400 | Datos inválidos |
| 401 | No autenticado (sin token, inválido o vencido) |
| 403 | Autenticado, pero sin permiso para el recurso |
| 404 | Recurso no encontrado |
| 409 | Conflicto (por ejemplo, email ya registrado) |
