# Este es el puente real con todus-sdk dentro de la apk
from todus import ToDusClient2
import json, threading, base64

client = None
mi_numero = ""
servidor = ""
callback_java = None

def conectar(numero, server, callback):
    global client, mi_numero, servidor, callback_java
    mi_numero = numero
    servidor = server
    callback_java = callback
    try:
        client = ToDusClient2(numero)
        client.login_with_phone_only()
        callback_java(f"✅ CONECTADO AL SERVIDOR {server} con cuenta {numero}")
        # Escuchar en hilo aparte
        threading.Thread(target=lambda: client.listen_messages(client.token, on_mensaje), daemon=True).start()
        return True
    except Exception as e:
        callback_java(f"❌ Error conectar: {e}")
        return False

def on_mensaje(msg):
    try:
        body = msg.get('body') or msg.get('text') or ""
        if body.startswith("PROXY_RESP:"):
            # Lo pasamos a Kotlin para armar la página
            if callback_java:
                callback_java("PROXY_RESP_DATA:" + body[len("PROXY_RESP:"):])
        else:
            if callback_java:
                callback_java(f"📩 De servidor: {body[:100]}")
    except Exception as e:
        pass

def enviar_proxy(id_val, url):
    global client
    if client is None:
        return False
    mensaje = f'PROXY: {{"id":"{id_val}","url":"{url}","method":"GET"}}'
    try:
        client.send_message(servidor, mensaje)
        return True
    except Exception as e:
        if callback_java:
            callback_java(f"❌ Error enviando PROXY: {e}")
        return False
