#!/usr/bin/env python3
"""Auditoría estática del código fuente. No sustituye un análisis del APK."""
import argparse
from pathlib import Path
import xml.etree.ElementTree as ET

A = '{http://schemas.android.com/apk/res/android}'
DOMINIOS = {'root','file','database','sharedpref','external','device_root','device_file','device_database','device_sharedpref'}
PERMISOS = {
    'ACCESS_COARSE_LOCATION', 'ACCESS_FINE_LOCATION', 'POST_NOTIFICATIONS',
    'SCHEDULE_EXACT_ALARM', 'VIBRATE', 'RECEIVE_BOOT_COMPLETED',
    'BLUETOOTH', 'BLUETOOTH_ADMIN', 'BLUETOOTH_SCAN', 'BLUETOOTH_ADVERTISE',
    'BLUETOOTH_CONNECT', 'INTERNET', 'ACCESS_NETWORK_STATE',
}
MANIFIESTOS = [
    'app/src/main/AndroidManifest.xml',
    'core/network/src/main/AndroidManifest.xml',
    'platform/bluetooth/src/main/AndroidManifest.xml',
    'platform/share/src/main/AndroidManifest.xml',
]

def auditar(raiz):
    errores = []
    def exigir(cond, msg):
        if not cond: errores.append(msg)
    xml = lambda ruta: ET.parse(raiz / ruta).getroot()
    for ruta in MANIFIESTOS:
        m = xml(ruta)
        for p in m:
            if p.tag.startswith('uses-permission'):
                nombre = p.get(A+'name', '')
                exigir(nombre in {'android.permission.'+x for x in PERMISOS}, f'{ruta}: permiso no revisado {nombre}')
                if nombre in {'android.permission.BLUETOOTH','android.permission.BLUETOOTH_ADMIN'}:
                    exigir(p.get(A+'maxSdkVersion')=='30', f'{nombre}: falta límite API 30')
                if nombre=='android.permission.BLUETOOTH_SCAN':
                    exigir(p.get(A+'usesPermissionFlags')=='neverForLocation', 'BLE: falta neverForLocation')
        app = m.find('application')
        if app is None: continue
        for c in app:
            if c.tag not in {'activity','activity-alias','provider','receiver','service'}: continue
            nombre = c.get(A+'name','')
            esperado = 'true' if ruta==MANIFIESTOS[0] and c.tag=='activity' and nombre=='.MainActivity' else 'false'
            exigir(c.get(A+'exported')==esperado, f'{ruta}: exposición inesperada {nombre}')
            if c.tag=='provider':
                exigir(c.get(A+'grantUriPermissions')=='true', f'{nombre}: concesiones no declaradas')
    app = xml(MANIFIESTOS[0]).find('application')
    for k,v in {'allowBackup':'false','usesCleartextTraffic':'false','networkSecurityConfig':'@xml/seguridad_red','fullBackupContent':'@xml/excluir_respaldo','dataExtractionRules':'@xml/excluir_extraccion'}.items():
        exigir(app.get(A+k)==v, f'application: {k} debe ser {v}')
    exigir(app.get(A+'debuggable','false')=='false','application: depuración activada explícitamente')
    res='app/src/main/res/xml/'
    red=xml(res+'seguridad_red.xml')
    exigir(len(red)==1 and red.find('base-config') is not None and red.find('base-config').get('cleartextTrafficPermitted')=='false','red: política base inesperada')
    exigir([c.get('src') for c in red.iter('certificates')]==['system'],'red: anclas distintas del sistema')
    respaldo=xml(res+'excluir_respaldo.xml')
    extraccion=xml(res+'excluir_extraccion.xml')
    exigir(respaldo.tag=='full-backup-content','respaldo: raíz incorrecta')
    exigir(extraccion.tag=='data-extraction-rules','extracción: raíz incorrecta')
    for nombre,seccion in [('legado',respaldo),('nube',extraccion.find('cloud-backup')),('transferencia',extraccion.find('device-transfer'))]:
        exigir(seccion is not None and {(e.get('domain'),e.get('path')) for e in seccion}=={(d,'./') for d in DOMINIOS} and all(e.tag=='exclude' for e in seccion), f'{nombre}: exclusiones incompletas')
    rutas=xml('platform/share/src/main/res/xml/rutas_compartir.xml')
    exigir(len(rutas)==1 and rutas[0].tag=='cache-path' and rutas[0].get('path')=='compartir/','FileProvider: ruta más amplia que la caché autorizada')
    return errores

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--raiz',type=Path,default=Path(__file__).resolve().parents[2])
    args=parser.parse_args()
    try: errores=auditar(args.raiz)
    except (OSError, ET.ParseError, AttributeError) as e: errores=[str(e)]
    for e in errores: print('ERROR:', e)
    if not errores: print('Auditoría estática de cuatro manifiestos y cuatro políticas XML: correcta.')
    return int(bool(errores))

if __name__=='__main__':
    raise SystemExit(main())
