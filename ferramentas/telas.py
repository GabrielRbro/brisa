#!/usr/bin/env python3
"""Percorre o app num emulador, tira capturas e falha se algo quebrar. Usado pelo telas.yml."""
import pathlib, re, subprocess, sys, time
import xml.etree.ElementTree as ET

PKG = "com.gabrielrbro.brisa"
SAIDA = pathlib.Path("telas"); SAIDA.mkdir(exist_ok=True)
falhas = []

def adb(*a, binario=False):
    r = subprocess.run(["adb", *a], capture_output=True, timeout=120)
    return r.stdout if binario else (r.stdout + r.stderr).decode(errors="replace")

def sh(cmd): return adb("shell", cmd)

def foto(nome, espera=1.5):
    time.sleep(espera)
    (SAIDA / f"{nome}.png").write_bytes(adb("exec-out", "screencap", "-p", binario=True))
    print("captura", nome, flush=True)

def achar(texto):
    sh("rm -f /sdcard/j.xml; uiautomator dump /sdcard/j.xml")
    xml = sh("cat /sdcard/j.xml")
    try:
        raiz = ET.fromstring(xml[xml.index("<?xml"):])
    except (ValueError, ET.ParseError):
        return None
    for exato in (True, False):
        for n in raiz.iter("node"):
            for v in (n.get("text", ""), n.get("content-desc", "")):
                if v and (v.lower() == texto.lower() if exato else texto.lower() in v.lower()):
                    x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", n.get("bounds")))
                    return (x1, y1, x2, y2)
    return None

def tocar(texto, obrigatorio=True, tentativas=4):
    for i in range(tentativas):
        b = achar(texto)
        if b:
            sh(f"input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}"); time.sleep(1.2); return True
        if i >= 1: sh("input swipe 540 1700 540 1000 400")
        time.sleep(1)
    if obrigatorio: falhas.append(f"não achei '{texto}'")
    return False

def slider(titulo, fracao):
    b = achar(titulo)
    if not b: falhas.append(f"slider '{titulo}' sumiu"); return
    # O nome do slider pode vir do rótulo ou da própria barra; a barra fica logo abaixo do rótulo.
    y = (b[1] + b[3]) // 2 + (110 if b[3] - b[1] < 100 else 0)
    sh(f"input swipe 200 {y} {int(120 + 840 * fracao)} {y} 500"); time.sleep(1)

def memoria():
    x = sh(f"run-as {PKG} cat shared_prefs/ventilador.xml")
    return dict(re.findall(r'name="(\w+)" value="([^"]+)"', x))

def conferir(nome, ok):
    print(("ok    " if ok else "FALHA ") + nome, flush=True)
    if not ok: falhas.append(nome)

sh("settings put system time_12_24 24")
adb("root"); time.sleep(4); adb("wait-for-device")
sh("logcat -c")
sh(f"am start -W -n {PKG}/.MainActivity"); foto("1-app", 4)

slider("Brilho", 0.5); foto("2-brilho-no-meio", 5)
m = memoria(); print(m)
conferir("brilho saiu do máximo e ficou calibrado", 3 <= int(m.get("brilho", 99)) <= 10 and m.get("brilhoCerto") == "true")
slider("Cor", 0.05); foto("3-cor-quente", 5)
m = memoria(); print(m)
conferir("cor foi para o lado quente", int(m.get("cor", 99)) <= 2 and m.get("corCerta") == "true")

tocar("Ajustes"); foto("4-ajustes")
tocar("Adicionar atalho na barra"); foto("5-pedido-do-atalho")
tocar("Add tile", obrigatorio=False)
tocar("Adicionar widget"); foto("6-pedido-do-widget", 3)
tocar("Add to home screen", obrigatorio=False); time.sleep(2)
sh("input keyevent HOME"); foto("7-widget-na-tela-inicial", 3)
ids = re.findall(r"id=(\d+)", sh("dumpsys appwidget").split("Hosts:")[0].split("Widgets:")[-1])
print("widgets", ids)

sh(f"am start -W -n {PKG}/.widget.ConfigWidgetActivity --ei appWidgetId {ids[0] if ids else 999}"); foto("8-config-do-widget", 3)
sh("input keyevent HOME")

sh(f"cmd statusbar add-tile {PKG}/.AtalhoTile"); time.sleep(1)
sh("cmd statusbar expand-settings"); foto("9-barra", 2)
sh("cmd statusbar collapse"); time.sleep(1)
sh("am start -W -a android.settings.SETTINGS"); time.sleep(1)
sh(f"cmd statusbar click-tile {PKG}/.AtalhoTile"); foto("10-modal", 3)
conferir("modal está na frente", "PainelActivity" in sh("dumpsys activity activities | grep -E 'ResumedActivity'"))
tocar("Vento"); foto("11-modal-com-vento", 2)
sh("input tap 540 250"); time.sleep(1.5)
frente = sh("dumpsys activity activities | grep -E 'ResumedActivity'")
conferir("tocar fora fecha o modal e volta para o app de antes", "PainelActivity" not in frente and "settings" in frente.lower())
conferir("vento ficou ligado depois do modal", memoria().get("vento") == "true")

sh(f"am start -W -n {PKG}/.MainActivity"); time.sleep(1); sh("input keyevent BACK"); foto("12-app-ventando", 3)
sh("input keyevent HOME"); foto("13-widget-atualizado", 2)
sh(f"am broadcast -n {PKG}/.widget.AcaoReceiver -d brisa://vento/0"); time.sleep(2)

# Atualização de verdade: a versão instalada aqui é a 1, então qualquer release seguinte serve.
versao = lambda: int(re.search(r"versionCode=(\d+)", sh(f"dumpsys package {PKG}")).group(1))
sh(f"appops set {PKG} REQUEST_INSTALL_PACKAGES allow")
sh(f"am force-stop {PKG}")
sh(f"am start -W -n {PKG}/.MainActivity"); foto("14-aviso-de-atualizacao", 5)
if achar("Atualizar agora"):
    tocar("Atualizar agora"); foto("15-atualizando", 5)
    for _ in range(12):
        if versao() > 1: break
        tocar("Update", obrigatorio=False, tentativas=1); time.sleep(3)
    print("versão depois:", versao())
    conferir("atualizou pelo GitHub", versao() > 1)
    sh(f"am start -W -n {PKG}/.MainActivity"); foto("16-depois-de-atualizar", 4)
else:
    print("sem versão nova para testar a atualização")

log = sh("logcat -d")
(SAIDA / "log.txt").write_text("\n".join(l for l in log.splitlines() if "AndroidRuntime" in l or "Brisa" in l or "AppWidget" in l))
conferir("nenhuma quebra", "FATAL EXCEPTION" not in log or PKG not in log[log.find("FATAL EXCEPTION"):][:600])
print("FALHAS:", falhas or "nenhuma")
(SAIDA / "resultado.txt").write_text("\n".join(falhas) or "tudo certo")
sys.exit(bool(falhas))
