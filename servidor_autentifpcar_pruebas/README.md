# Servidor Python de pruebas para AutentIFPcar

Este servidor **no sustituye** el backend Spring Boot. Sirve para probar el cliente Android sin MySQL.

## Cuenta de demostración

- Usuario: `demo`
- Contraseña: `Demo1234!`
- Rol: `INDIVIDUAL`

La cuenta solo existe en memoria. No hay un endpoint de registro.

## Inicio (Git Bash en Windows)

Desde esta carpeta:

```bash
py -m venv .venv
./.venv/Scripts/python.exe -m pip install -r requirements.txt
./.venv/Scripts/python.exe servidor.py
```

Si `py` no existe, usa `python` para crear el entorno virtual.

Abre `http://127.0.0.1:5000/` para ver el estado.

## Android Emulator

Configura `mobile-app/AutentIFPcar/app/src/debug/res/values/config.xml` así:

```xml
<resources>
    <string name="api_base_url" translatable="false">http://10.0.2.2:5000</string>
</resources>
```

El emulador Android accede a `127.0.0.1` del ordenador mediante `10.0.2.2`.

Para volver a Spring Boot, restaura el puerto `8080`.

## Endpoints

- `POST /api/auth/login` recibe `{"username":"demo","password":"Demo1234!"}` y devuelve `{"token":"...","role":"INDIVIDUAL"}`.
- `GET /api/auth/me` requiere `Authorization: Bearer <JWT>` y devuelve datos de usuario.
- `GET /api/public/vehicles/plate/1234ABC` devuelve un vehículo ficticio.

## Advertencias

Solo para desarrollo local: el usuario y la contraseña de ejemplo están escritos en código. El servidor escucha en `127.0.0.1`, no se debe exponer a Internet. El JWT dura 2 horas, y reiniciar el servidor invalida los JWT anteriores. No guarda documentos ni solicitudes.

Agrega `.venv/` al `.gitignore` antes de incluir la carpeta en Git.
