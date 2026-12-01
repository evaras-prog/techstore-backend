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

## Endpoints de boletas - resumen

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

<!-- MODULO_BOLETAS_EP3 -->

## Módulo de boletas y detalles de compra

El módulo permite registrar compras, calcular sus totales,
descontar el stock disponible y consultar las boletas
almacenadas en la base de datos MySQL.

La boleta corresponde a un registro interno de compra
del proyecto académico. No representa un documento
tributario electrónico emitido por el SII.

### Endpoints REST

URL base: `http://localhost:8080/api/v1`

| Método | Endpoint | Descripción | Roles autorizados |
|--------|----------|-------------|-------------------|
| GET | `/boletas` | Listar boletas | ADMIN, VENDEDOR |
| GET | `/boletas/{id}` | Consultar boleta por ID | ADMIN, VENDEDOR |
| POST | `/boletas` | Registrar una compra | ADMIN, CLIENTE |

No se habilitan operaciones PUT, PATCH ni DELETE
sobre las boletas.

### Autenticación y autorización

Las solicitudes requieren un token JWT válido,
enviado mediante la cabecera:

```http
Authorization: Bearer <token>
Content-Type: application/json
```

El usuario comprador se obtiene desde la identidad
autenticada mediante JWT.

El cliente no debe enviar un identificador de usuario,
precios unitarios, subtotales ni el total de la compra.

Estos valores son determinados por el backend.

| Operación | ADMIN | VENDEDOR | CLIENTE |
|-----------|-------|----------|---------|
| Listar boletas | Sí | Sí | No |
| Consultar boleta | Sí | Sí | No |
| Registrar compra | Sí | No | Sí |
| Modificar boleta | No | No | No |
| Eliminar boleta | No | No | No |

### Registrar una compra

**POST `/api/v1/boletas`**

Roles autorizados: ADMIN y CLIENTE.

Ejemplo de solicitud JSON:

```json
{
  "detalles": [
    {
      "productoId": 7,
      "cantidad": 2
    },
    {
      "productoId": 8,
      "cantidad": 1
    }
  ]
}
```

Validaciones de la solicitud:

- La lista de detalles es obligatoria.
- Debe contener entre 1 y 100 líneas.
- Cada detalle debe contener un productoId válido.
- Los identificadores deben ser positivos.
- Las cantidades deben ser enteros positivos.
- Los productos deben existir.
- Debe existir stock suficiente para toda la compra.

Si un producto aparece varias veces, sus cantidades
se consolidan antes de validar la disponibilidad.

### Respuesta de compra exitosa

Código HTTP: `201 Created`.

Ejemplo ilustrativo basado en las pruebas realizadas
durante la evaluación:

```json
{
  "id": 1,
  "usuarioId": 6,
  "usuarioNombre": "Cliente Boletas Test",
  "usuarioEmail": "boletas-881e5825@example.test",
  "fecha": "2026-12-01T21:22:24.293952Z",
  "total": 259990,
  "detalles": [
    {
      "id": 1,
      "productoId": 7,
      "nombreProducto": "Producto Normal Test",
      "cantidad": 2,
      "precioUnitario": 100000,
      "subtotal": 200000
    },
    {
      "id": 2,
      "productoId": 8,
      "nombreProducto": "Producto Oferta Test",
      "cantidad": 1,
      "precioUnitario": 59990,
      "subtotal": 59990
    }
  ]
}
```

Los identificadores anteriores corresponden a registros
temporales utilizados durante las pruebas.
No deben utilizarse como identificadores permanentes.

Los importes se representan como números enteros
en pesos chilenos (CLP).

La respuesta utiliza BoletaResponse y DetalleResponse,
evitando exponer directamente las entidades JPA
o las contraseñas de los usuarios.

### Listar boletas

**GET `/api/v1/boletas`**

Roles autorizados: ADMIN y VENDEDOR.

Código HTTP: `200 OK`.

Devuelve una lista de objetos BoletaResponse,
ordenada por fecha descendente e identificador descendente.

Si no existen compras registradas, devuelve:

```json
[]
```

### Consultar una boleta

**GET `/api/v1/boletas/{id}`**

Roles autorizados: ADMIN y VENDEDOR.

Devuelve la información de la boleta solicitada,
incluyendo el comprador, fecha, total y detalles.

Código HTTP:

- 200: boleta encontrada.
- 404: boleta inexistente.

### Códigos de respuesta HTTP

| Código | Estado | Descripción |
|--------|--------|-------------|
| 200 | OK | Consulta realizada correctamente |
| 201 | Created | Compra registrada |
| 400 | Bad Request | Solicitud o datos inválidos |
| 401 | Unauthorized | Autenticación ausente o inválida |
| 403 | Forbidden | Rol sin autorización |
| 404 | Not Found | Usuario, producto o boleta inexistente |
| 409 | Conflict | Stock insuficiente u otro conflicto de negocio |

Ejemplo de respuesta por stock insuficiente:

```json
{
  "status": 409,
  "error": "Conflict",
  "mensaje": "Stock insuficiente para: Producto Concurrencia Test",
  "ruta": "/api/v1/boletas",
  "detalles": {}
}
```

El manejador global de excepciones centraliza
las respuestas de error de la aplicación.

### Reglas de negocio

1. Identificar al comprador mediante el token JWT.
2. Consolidar productos repetidos en la solicitud.
3. Consultar y bloquear los productos por identificador.
4. Validar la disponibilidad de todas las unidades.
5. Obtener el precio vigente desde la base de datos.
6. Aplicar el precio de oferta cuando corresponda
   y sea válido.
7. Calcular cada subtotal y el total de la compra.
8. Descontar el stock de los productos.
9. Persistir la boleta y sus detalles.
10. Devolver la respuesta mediante un DTO.

Fórmulas utilizadas:

- Subtotal = cantidad x precio unitario.
- Total = suma de los subtotales.
- Stock final = stock inicial - cantidad comprada.

Los detalles conservan el nombre y precio unitario
del producto al momento de registrar la compra.

Las modificaciones posteriores de precios no alteran
los importes históricos almacenados en las boletas.

### Modelo de datos

Entidades incorporadas:

- Boleta.
- DetalleBoleta.

Relaciones:

| Entidad principal | Entidad relacionada | Cardinalidad |
|-------------------|---------------------|--------------|
| Usuario | Boleta | 1:N |
| Boleta | DetalleBoleta | 1:N |
| Producto | DetalleBoleta | 1:N |

La persistencia se realiza mediante Spring Data JPA,
Hibernate y MySQL con el motor InnoDB.

Las claves foráneas mantienen la integridad referencial
entre los registros.

La eliminación de un usuario o producto asociado
a una compra puede ser rechazada por las restricciones
de integridad referencial.

### Transacciones y concurrencia

El método de registro de compras utiliza `@Transactional`
para agrupar las operaciones de persistencia.

El repositorio de productos incorpora un método con
`PESSIMISTIC_WRITE` para bloquear los registros
durante el procesamiento de una compra.

Los productos se consultan en orden ascendente de
identificador para reducir el riesgo de interbloqueos.

Si una operación produce una excepción no controlada
de tipo RuntimeException, la transacción puede revertirse
según las reglas de rollback de Spring.

Se realizaron pruebas de rollback después de escrituras
en H2 y pruebas de compras concurrentes en H2 y MySQL.

En MySQL, dos solicitudes de compra sobre un producto
con stock inicial de una unidad obtuvieron:

- Una respuesta HTTP 201.
- Una respuesta HTTP 409.
- Una sola boleta adicional registrada.
- Stock final igual a cero.

Este resultado verifica el escenario probado entre
compras. No constituye una garantía frente a todas
las condiciones de concurrencia posibles.

Queda pendiente verificar específicamente la interacción
entre compras y actualizaciones administrativas
simultáneas del inventario.

### Estructura del módulo

```text
controller/
    BoletaController.java

service/
    BoletaService.java

dto/
    BoletaRequest.java
    BoletaResponse.java

model/
    Boleta.java
    DetalleBoleta.java

repository/
    BoletaRepository.java
    DetalleBoletaRepository.java
    ProductoRepository.java

config/
    SecurityConfig.java
```

Se mantiene la separación de responsabilidades entre
controladores, servicios y repositorios.

### Documentación Swagger

Swagger UI:

`http://localhost:8080/swagger-ui/index.html`

Documento OpenAPI:

`http://localhost:8080/v3/api-docs`

Los tres endpoints del módulo se encuentran registrados
en OpenAPI bajo la sección Boletas.

### Pruebas automatizadas

Para ejecutar la suite completa del backend:

```powershell
.\mvnw.cmd clean test
```

Para ejecutar las pruebas unitarias del módulo:

```powershell
.\mvnw.cmd "-Dtest=BoletaServiceTest" test
```

Para ejecutar las pruebas de integración:

```powershell
.\mvnw.cmd "-Dtest=ApiBoletasTest" test
```

Resultados verificados el 1 de diciembre de 2026
en la rama feature/boletas:

| Clase de prueba | Pruebas | Fallos | Errores |
|-----------------|---------|--------|---------|
| BoletaServiceTest | 16 | 0 | 0 |
| ApiBoletasTest | 18 | 0 | 0 |
| Suite completa del backend | 72 | 0 | 0 |

Las 34 pruebas propias del módulo están incluidas
en las 72 pruebas totales del backend de esta rama.

BoletaServiceTest utiliza JUnit y Mockito para verificar
la lógica de negocio de forma aislada.

ApiBoletasTest utiliza Spring Boot, MockMvc y una
base de datos H2 independiente.

Las pruebas comprueban:

- Cálculo de precios, subtotales y totales.
- Aplicación de ofertas.
- Descuento de stock.
- Consolidación de productos repetidos.
- Validación de solicitudes.
- Manejo de excepciones.
- Autenticación y autorización por roles.
- Persistencia de boletas y detalles.
- Rollback transaccional.
- Compras concurrentes.

### Verificación funcional con MySQL y Postman

Las pruebas funcionales se realizaron con MySQL 8.4.3
y Spring Boot 4.1.2.

Se verificó una compra por 259990 CLP, incluyendo
dos productos normales y un producto en oferta.

También se verificó una compra concurrente por 25000 CLP.

Las consultas SQL confirmaron la integridad de los
totales, los detalles y el descuento de stock.

Resultado de Postman Collection Runner:

| Indicador | Resultado |
|-----------|-----------|
| Solicitudes de la colección | 15 |
| Aserciones aprobadas | 29 |
| Aserciones fallidas | 0 |
| Errores | 0 |
| Iteraciones | 1 |
| Duración total | 8901 ms |
| Tiempo promedio de respuesta | 332 ms |

Los datos temporales utilizados durante las pruebas
fueron eliminados mediante una limpieza transaccional
controlada, conservando los dos usuarios originales,
las cinco categorías y los seis productos originales.

La colección de evidencias utiliza identificadores
temporales y necesita recrear sus datos de prueba
para poder ejecutarse nuevamente con los mismos resultados.

### Consideraciones para la integración con React

El frontend deberá:

- Enviar el token JWT mediante Authorization Bearer.
- Enviar únicamente los identificadores de productos
  y las cantidades seleccionadas para la compra.
- Utilizar el total devuelto por el backend.
- Actualizar el carrito después de una compra exitosa.
- Consultar nuevamente el catálogo para actualizar
  el stock disponible.
- Evitar descontar stock de manera duplicada.
- Mostrar mensajes adecuados ante errores HTTP.
- Restringir la consulta de boletas a ADMIN y VENDEDOR.

El módulo no incorpora procesamiento real de pagos,
emisión tributaria, eliminación de boletas
ni cambios de estado de pedidos.

<!-- TESTING_CONJUNTO_EP3 -->

### Resultado conjunto de testing

Fecha de verificacion: 01/12/2026.

Despues de integrar el modulo de usuarios desde main
en la rama feature/boletas, se ejecuto la suite completa
mediante JUnit, Mockito, Spring Boot, MockMvc y H2.

| Clase de prueba | Pruebas | Fallos | Errores |
|---|---:|---:|---:|
| ApiBoletasTest | 18 | 0 | 0 |
| ApiSeguridadTest | 17 | 0 | 0 |
| ApiUsuariosTest | 12 | 0 | 0 |
| AuthServiceTest | 7 | 0 | 0 |
| BoletaServiceTest | 16 | 0 | 0 |
| JwtServiceTest | 5 | 0 | 0 |
| ProductoServiceTest | 8 | 0 | 0 |
| UsuarioServiceTest | 13 | 0 | 0 |
| TechstoreBackendApplicationTests | 1 | 0 | 0 |
| **Total** | **97** | **0** | **0** |

- Pruebas aprobadas: 97 de 97.
- Pruebas omitidas: 0.
- Tiempo total de ejecucion: 35,905 segundos.
- Resultado Maven: BUILD SUCCESS.

Distribucion de las pruebas:

- Suite original del backend: 38 pruebas.
- Modulo de usuarios: 25 pruebas.
- Modulo de boletas: 34 pruebas.

Los resultados corresponden a la cantidad de casos
de prueba aprobados y no a cobertura de codigo.

La integracion conservo las reglas de seguridad JWT,
los permisos de ambos modulos y las funcionalidades
originales verificadas por la suite.
