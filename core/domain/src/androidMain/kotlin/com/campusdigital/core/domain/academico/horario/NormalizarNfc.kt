package com.campusdigital.core.domain.academico.horario

import java.text.Normalizer

internal actual fun normalizarNfc(texto: String): String = Normalizer.normalize(texto, Normalizer.Form.NFC)
