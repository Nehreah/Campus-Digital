# Reglas de consumidor de :platform:pdf (plan 4.2).
#
# PdfBox-Android incluye sus propias reglas de R8 en el AAR. Este archivo es el
# punto donde se añadirán las excepciones que la verificación de release pida,
# sin meterlas en el módulo :app.

# PdfBox comprueba con Class.forName si está instalado el decodificador
# opcional JPEG 2000. El importador extrae texto y no necesita ese códec.
-dontwarn com.gemalto.jp2.JP2Decoder
