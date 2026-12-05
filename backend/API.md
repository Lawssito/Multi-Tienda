# StockMulti API: endpoints

Base local: `http://localhost:8080` (desde el emulador: `http://10.0.2.2:8080`)

Todas las rutas `/api/**` exigen el header `Authorization: Bearer <token>`, salvo `/api/auth/**`.
Los errores siempre vuelven como JSON: `{"status", "mensaje", "errores": {campo: mensaje}, "fecha"}`.

## Cuentas demo (clave `opedemo123`)
| Correo | Rol | Sucursal |
|---|---|---|
| admin@stockmulti.com | ADMINISTRADOR | — |
| operador@stockmulti.com | OPERADOR | la elige al entrar |
| encargado@stockmulti.com | ENCARGADO | Sucursal Centro |
| encargado.norte@stockmulti.com | ENCARGADO | Sucursal Norte |
| gerencia@stockmulti.com | GERENCIA | todas |

## Autenticación (públicas)
| Método | Ruta | Body | Respuesta |
|---|---|---|---|
| POST | /api/auth/login | `{"email","password"}` | 200 `{token, usuario}` · 401 clave mala · 403 cuenta pendiente |
| POST | /api/auth/registro | `{"nombre","email","telefono","password"}` | 201 usuario (queda `aprobado:false`, pendiente) · 409 correo repetido |
| POST | /api/auth/recuperar | `{"email"}` | 200 `{mensaje}`. El código (6 dígitos, 15 min) NO se devuelve: lo ve el administrador en `/api/usuarios/recuperaciones` |
| POST | /api/auth/restablecer | `{"email","codigo","nuevaPassword"}` | 200 · 400 código incorrecto o vencido |

## Usuarios (con token)
| Método | Ruta | Quién | Body |
|---|---|---|---|
| GET | /api/usuarios/me | todos | — |
| PUT | /api/usuarios/me | todos | `{"nombre","telefono"}` |
| PUT | /api/usuarios/me/password | todos | `{"actual","nueva"}` |
| GET | /api/usuarios?pendientes=true | ADMINISTRADOR | — (sin el parámetro: todas las cuentas) |
| GET | /api/usuarios/recuperaciones | ADMINISTRADOR | — → `[{id,nombre,email,codigo,segundosRestantes}]` |
| PUT | /api/usuarios/{id}/acceso | ADMINISTRADOR | `{"rol","sucursalId","activo"}` (ENCARGADO exige sucursalId; la cuenta queda `aprobado:true`) |
| DELETE | /api/usuarios/{id} | ADMINISTRADOR | — |

## Sucursales (con token)
| Método | Ruta | Quién | Body |
|---|---|---|---|
| GET | /api/sucursales?activas=true | todos | — |
| GET | /api/sucursales/{id} | todos | — |
| POST | /api/sucursales | GERENCIA, ADMINISTRADOR | `{"nombre","direccion"}` |
| PUT | /api/sucursales/{id} | GERENCIA, ADMINISTRADOR | `{"nombre","direccion","activa"}` |
| PATCH | /api/sucursales/{id}/estado?activa=false | GERENCIA, ADMINISTRADOR | — |
| DELETE | /api/sucursales/{id} | GERENCIA, ADMINISTRADOR | — (409 si tiene usuarios) |

## Datos demo que se cargan solos
- 12 productos (los mismos de la app) con stock repartido entre Sucursal Centro, Sucursal Norte y Bodega Central.
- Despachos `DSP-0042` (Distribuidora Andes, 5 productos) y `DSP-0043` (Papelera del Sur, 2 productos) hacia Sucursal Centro.
- Fechas: todas viajan como milisegundos (epoch millis), igual que en Room.
- Un ENCARGADO solo puede operar en su sucursal (si no, 403).

## Productos
| Método | Ruta | Quién | Body |
|---|---|---|---|
| GET | /api/productos?q=texto | todos | — (busca por nombre, código o categoría) |
| GET | /api/productos/{id} | todos | — |
| GET | /api/productos/codigo/{codigoBarras} | todos | — (para el escáner) |
| POST | /api/productos | GERENCIA, ADMINISTRADOR | `{"nombre","codigoBarras","categoria","stockMinimo"}` (409 si el código existe) |
| PUT | /api/productos/{id} | GERENCIA, ADMINISTRADOR | igual que POST |
| DELETE | /api/productos/{id} | GERENCIA, ADMINISTRADOR | — (409 si tiene stock o movimientos) |

## Stock
| Método | Ruta | Quién | Notas |
|---|---|---|---|
| GET | /api/stock?sucursalId=1 | todos | stock de una sucursal con `bajoMinimo` |
| GET | /api/stock/producto/{id} | todos | un producto en todas las sucursales |
| GET | /api/stock/global | GERENCIA, ADMINISTRADOR | todo el stock de todas las sucursales |

## Movimientos
| Método | Ruta | Quién | Body / params |
|---|---|---|---|
| GET | /api/movimientos | todos | `?sucursalId&productoId&tipo&desde&hasta&limite` (todos opcionales, limite 100 por defecto) |
| GET | /api/movimientos/resumen?sucursalId=1 | todos | entradas, salidas, movimientos y contados de hoy |
| POST | /api/movimientos | OPERADOR, ENCARGADO | `{"productoId","sucursalId","tipo":"ENTRADA\|SALIDA\|AJUSTE","cantidad","motivo"}` (AJUSTE exige motivo; 409 si la salida deja stock negativo) |
| PUT | /api/movimientos/{id} | OPERADOR, ENCARGADO | `{"cantidad","motivo"}` (corrige y recalcula el stock) |
| DELETE | /api/movimientos/{id} | OPERADOR, ENCARGADO | — (revierte el efecto en el stock) |

## Conteo masivo
| Método | Ruta | Quién | Body |
|---|---|---|---|
| POST | /api/conteos | OPERADOR | `{"sucursalId"}` (si ya hay uno EN_CURSO, devuelve ese) |
| GET | /api/conteos?sucursalId=1&estado=ENVIADO | todos | estados: EN_CURSO, ENVIADO, APROBADO, RECHAZADO |
| GET | /api/conteos/ultimo?sucursalId=1 | todos | — |
| GET | /api/conteos/{id} | todos | — |
| PUT | /api/conteos/{id}/productos/{productoId} | OPERADOR | `{"contado":20,"recontar":false}` |
| POST | /api/conteos/{id}/enviar | OPERADOR | — |
| POST | /api/conteos/{id}/aprobar | ENCARGADO (su sucursal), GERENCIA | — (crea un AJUSTE "Conteo masivo" por cada diferencia) |
| POST | /api/conteos/{id}/rechazar | ENCARGADO (su sucursal), GERENCIA | `{"motivo"}` |
| GET | /api/conteos/descalces | GERENCIA, ADMINISTRADOR | diferencias de los conteos aprobados |

## Despachos (cajas con QR)
| Método | Ruta | Quién | Body |
|---|---|---|---|
| GET | /api/despachos?sucursalId=1 | todos | despachos aún no recibidos |
| GET | /api/despachos/codigo/DSP-0042 | todos | — |
| POST | /api/despachos | GERENCIA, ADMINISTRADOR | `{"sucursalId","proveedor","guia","lineas":[{"productoId","esperado"}]}` (el código DSP-XXXX se genera solo) |

## Recepción de cajas
| Método | Ruta | Quién | Body |
|---|---|---|---|
| POST | /api/recepciones | OPERADOR | `{"codigoDespacho":"DSP-0042","sucursalId":1}` (409 si la caja va a otra sucursal) |
| GET | /api/recepciones?sucursalId=1&estado=ENVIADA | todos | estados: EN_CURSO, ENVIADA, REVISADA |
| GET | /api/recepciones/{id} | todos | líneas y totales |
| POST | /api/recepciones/{id}/lecturas | OPERADOR | `{"codigoBarras"}` (+1 unidad recibida) |
| PUT | /api/recepciones/{id}/productos/{productoId} | OPERADOR | `{"recibido":10}` |
| PUT | /api/recepciones/detalles/{detalleId}/danado | OPERADOR | `{"cantidad","motivo","nota"}` |
| POST | /api/recepciones/{id}/enviar | OPERADOR | — (las unidades buenas entran al stock como ENTRADA) |
| PUT | /api/recepciones/detalles/{detalleId}/decision | ENCARGADO | `{"decision":"RECLAMAR\|ESPERAR\|DEVOLVER\|BAJA\|LIBERAR\|ACEPTAR"}` (se puede cambiar; LIBERAR y DEVOLVER mueven stock) |
| POST | /api/recepciones/{id}/revisada | ENCARGADO | — (409 si falta decidir alguna diferencia) |
| GET | /api/recepciones/incidencias | GERENCIA, ADMINISTRADOR | diferencias de recepciones revisadas |

## Reposiciones
| Método | Ruta | Quién | Body |
|---|---|---|---|
| GET | /api/reposiciones?sucursalId&estado | todos | estados: PENDIENTE, APROBADA, RECHAZADA |
| POST | /api/reposiciones | ENCARGADO (su sucursal) | `{"sucursalId","productoId","cantidad","urgente","nota"}` |
| POST | /api/reposiciones/{id}/aprobar | GERENCIA | `{"cantidad","proveedor"}` (crea un despacho DSP-XXXX) |
| POST | /api/reposiciones/{id}/rechazar | GERENCIA | `{"motivo"}` |
| DELETE | /api/reposiciones/{id} | ENCARGADO (su sucursal) | quita del historial una reposición APROBADA o RECHAZADA (204); una PENDIENTE responde 409 |

## Alertas revisadas
| Método | Ruta | Quién | Body |
|---|---|---|---|
| GET | /api/alertas/revisadas | GERENCIA, ADMINISTRADOR | — |
| POST | /api/alertas/revisadas | GERENCIA, ADMINISTRADOR | `{"clave","nota"}` |
| DELETE | /api/alertas/revisadas/{clave} | GERENCIA, ADMINISTRADOR | — |
