"""Servidor local de pruebas para la aplicación Android AutentIFPcar.

No es un backend de producción: incluye un usuario y un vehículo ficticios.
"""

from datetime import datetime, timedelta, timezone
import secrets

import jwt
from flask import Flask, jsonify, request
from werkzeug.security import check_password_hash, generate_password_hash

app = Flask(__name__)

# Cambia al reiniciar: los JWT anteriores dejan de ser válidos.
JWT_SECRET = secrets.token_hex(32)

# Usuario de demostración ya registrado (solo en memoria).
USER = {
    "username": "demo",
    "password_hash": generate_password_hash("Demo1234!"),
    "email": "demo@autentifpcar.local",
    "role": "INDIVIDUAL",
    "accountStatus": "ACTIVE",
}

# Vehículo de demostración para la búsqueda pública Android.
VEHICLE = {
    "vin": "WVWZZZ1JZXW000001",
    "licensePlate": "1234ABC",
    "brand": "Volkswagen",
    "model": "Golf",
    "manufacturingYear": 2018,
    "currentMileage": 85000,
}


@app.get("/")
def home():
    return jsonify({"message": "Servidor de pruebas AutentIFPcar activo"})


@app.post("/api/auth/login")
def login():
    data = request.get_json(silent=True)
    if not isinstance(data, dict):
        return jsonify({"error": "Se requiere un JSON válido"}), 400

    username = data.get("username")
    password = data.get("password")
    if not isinstance(username, str) or not isinstance(password, str):
        return jsonify({"error": "Usuario y contraseña obligatorios"}), 400

    if username.strip() != USER["username"] or not check_password_hash(
        USER["password_hash"], password
    ):
        return jsonify({"error": "Credenciales incorrectas"}), 401

    now = datetime.now(timezone.utc)
    token = jwt.encode(
        {
            "sub": USER["username"],
            "role": USER["role"],
            "iat": now,
            "exp": now + timedelta(hours=2),
        },
        JWT_SECRET,
        algorithm="HS256",
    )
    return jsonify({"token": token, "role": USER["role"]})


@app.get("/api/auth/me")
def me():
    header = request.headers.get("Authorization", "")
    if not header.startswith("Bearer "):
        return jsonify({"error": "Falta el token"}), 401

    token = header[len("Bearer "):].strip()
    try:
        claims = jwt.decode(
            token,
            JWT_SECRET,
            algorithms=["HS256"],
            options={"require": ["sub", "exp"]},
        )
    except jwt.InvalidTokenError:
        return jsonify({"error": "Token inválido o caducado"}), 401

    if claims.get("sub") != USER["username"]:
        return jsonify({"error": "Usuario inexistente"}), 401

    return jsonify(
        {
            "username": USER["username"],
            "email": USER["email"],
            "role": USER["role"],
            "accountStatus": USER["accountStatus"],
        }
    )


@app.get("/api/public/vehicles/plate/<plate>")
def vehicle_by_plate(plate):
    if plate.upper() != VEHICLE["licensePlate"]:
        return jsonify({"error": "Vehículo no encontrado"}), 404
    return jsonify(VEHICLE)


if __name__ == "__main__":
    print("Servidor de pruebas: http://127.0.0.1:5000")
    print("Usuario: demo | Contraseña: Demo1234! (solo desarrollo)")
    app.run(host="127.0.0.1", port=5000, debug=False)
