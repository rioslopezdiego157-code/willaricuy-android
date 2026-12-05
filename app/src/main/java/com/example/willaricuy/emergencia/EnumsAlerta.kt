package com.example.willaricuy.emergencia

enum class TipoAlerta { EMERGENCIA, UBICACION, CONTACTO, COMUNITARIA }

enum class EstadoAlerta { ACTIVA, FINALIZADA, CANCELADA, EXPIRADA }

enum class CanalEnvio { SMS, ENLACE }

enum class NivelUbicacion { APROXIMADA, PRECISA }

enum class EstadoEnvio { PENDIENTE, ACEPTADO_PROVEEDOR, CONFIRMADO, FALLIDO }
