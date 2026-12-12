"""WhiteShadow Launcher - лаунчер Minecraft для WhiteShadow Client.

Умеет: скачать Minecraft (1.20.1 / 1.8.9), Java, Fabric, Fabric API,
поставить мод WhiteShadow Client и запустить игру. Настройки сохраняются.
"""
import json
import os
import queue
import random
import re
import shutil
import subprocess
import sys
import threading
import time
import traceback
import urllib.parse
import urllib.request
import uuid
from pathlib import Path
import tkinter as tk

import customtkinter as ctk
import minecraft_launcher_lib as mll

VERSION = "1.0.0"
UA = {"User-Agent": f"WhiteShadowLauncher/{VERSION}"}

BG, PANEL, CARD, FIELD = "#0A0A0E", "#101015", "#15151B", "#1C1C24"
ACCENT, ACCENT_H, ACCENT_D = "#A855F7", "#9333EA", "#7C3AED"
TEXT, MUTED, DANGER, WARN, OK = "#FFFFFF", "#8A8A96", "#FF6B6B", "#F5B041", "#9BE564"

GAME_DIR = Path(os.environ.get("APPDATA") or Path.home()) / ".whiteshadow"
CFG_FILE = GAME_DIR / "launcher.json"
LOG_DIR = GAME_DIR / "logs"

PROFILES = {
    "1.20.1 - Fabric + WhiteShadow": {"mc": "1.20.1", "fabric": True},
    "1.20.1 - Vanilla": {"mc": "1.20.1", "fabric": False},
    "1.8.9 - Vanilla": {"mc": "1.8.9", "fabric": False},
}
DEFAULT_CFG = {"nick": "Player", "profile": next(iter(PROFILES)), "ram": 4, "verify": False}

STATUS_RU = {
    "Install java runtime": "Установка Java...",
    "Installation complete": "Установка завершена",
}


# ----------------------------------------------------------------- утилиты
def resource_dirs():
    dirs = []
    if getattr(sys, "frozen", False):
        dirs.append(Path(sys.executable).parent)
        if hasattr(sys, "_MEIPASS"):
            dirs.append(Path(sys._MEIPASS))
    dirs.append(Path(__file__).resolve().parent)
    return dirs


def find_resource(name):
    for d in resource_dirs():
        p = d / name
        if p.exists():
            return p
    return None


def find_client_jar():
    """Ищет WhiteShadowClient-*.jar рядом с лаунчером, в ./mods или внутри exe."""
    best = None
    for base in resource_dirs():
        for folder in (base / "mods", base):
            if not folder.is_dir():
                continue
            for p in folder.glob("WhiteShadowClient*.jar"):
                n = p.name.lower()
                if "sources" in n or "-dev" in n:
                    continue
                if best is None or p.name > best.name:
                    best = p
    return best


def load_cfg():
    cfg = dict(DEFAULT_CFG)
    try:
        cfg.update(json.loads(CFG_FILE.read_text(encoding="utf-8")))
    except Exception:
        pass
    if cfg["profile"] not in PROFILES:
        cfg["profile"] = DEFAULT_CFG["profile"]
    try:
        cfg["ram"] = max(2, min(16, int(cfg["ram"])))
    except Exception:
        cfg["ram"] = 4
    return cfg


def log(text):
    try:
        LOG_DIR.mkdir(parents=True, exist_ok=True)
        with open(LOG_DIR / "launcher.log", "a", encoding="utf-8") as f:
            f.write(f"[{time.strftime('%Y-%m-%d %H:%M:%S')}] {text}\n")
    except Exception:
        pass


def open_path(p: Path):
    p.mkdir(parents=True, exist_ok=True)
    try:
        if os.name == "nt":
            os.startfile(str(p))  # noqa
        elif sys.platform == "darwin":
            subprocess.Popen(["open", str(p)])
        else:
            subprocess.Popen(["xdg-open", str(p)])
    except Exception:
        pass


def http_json(url):
    req = urllib.request.Request(url, headers=UA)
    with urllib.request.urlopen(req, timeout=25) as r:
        return json.loads(r.read().decode("utf-8"))


def download(url, dest: Path, progress=None):
    dest.parent.mkdir(parents=True, exist_ok=True)
    tmp = dest.with_suffix(dest.suffix + ".part")
    req = urllib.request.Request(url, headers=UA)
    with urllib.request.urlopen(req, timeout=40) as r, open(tmp, "wb") as f:
        total = int(r.headers.get("Content-Length") or 0)
        done = 0
        while True:
            chunk = r.read(65536)
            if not chunk:
                break
            f.write(chunk)
            done += len(chunk)
            if progress and total:
                progress(done / total)
    tmp.replace(dest)


def version_id(v):
    return v["id"] if isinstance(v, dict) else v.id


def F(size=13, bold=False):
    return ctk.CTkFont(family="Segoe UI", size=size, weight="bold" if bold else "normal")


# ----------------------------------------------------------------- окно
class App(ctk.CTk):
    BANNER_W, BANNER_H = 614, 150

    def __init__(self):
        super().__init__(fg_color=BG)
        self.title("WhiteShadow Launcher")
        self.geometry("920x600")
        self.resizable(False, False)
        self.cfg = load_cfg()
        self.q = queue.Queue()
        self.busy = False
        self._max = 1

        self.build_sidebar()
        self.build_main()
        self.bind("<Return>", lambda e: self.play())
        self.protocol("WM_DELETE_WINDOW", self.on_close)

        ico = find_resource("icon.ico")
        if ico and os.name == "nt":  # CTk перезаписывает иконку через ~200 мс
            self.after(300, lambda: self._set_icon(str(ico)))
        self.attributes("-alpha", 0.0)
        self.after(30, self.center)
        self.fade_in()
        self.animate()
        self.poll()

    # ---- построение интерфейса
    def build_sidebar(self):
        sb = ctk.CTkFrame(self, width=250, corner_radius=0, fg_color=PANEL)
        sb.pack(side="left", fill="y")
        sb.pack_propagate(False)

        logo = tk.Canvas(sb, width=92, height=92, bg=PANEL, highlightthickness=0)
        logo.pack(pady=(46, 12))
        logo.create_rectangle(16, 16, 80, 80, fill=ACCENT_D, outline="")
        logo.create_rectangle(8, 8, 72, 72, fill="#FFFFFF", outline="")
        logo.create_text(40, 40, text="W", fill="#0C0C10", font=("Segoe UI", 38, "bold"))

        row = ctk.CTkFrame(sb, fg_color="transparent")
        row.pack()
        ctk.CTkLabel(row, text="WHITE", font=F(26, True), text_color=TEXT).pack(side="left")
        ctk.CTkLabel(row, text="SHADOW", font=F(26, True), text_color=ACCENT).pack(side="left")
        ctk.CTkLabel(sb, text="L A U N C H E R", font=F(11), text_color=MUTED).pack(pady=(2, 34))

        for text, fn in (
            ("   Открыть папку игры", lambda: open_path(GAME_DIR)),
            ("   Папка модов", lambda: open_path(GAME_DIR / "mods")),
            ("   Журнал запуска", lambda: open_path(LOG_DIR)),
        ):
            ctk.CTkButton(sb, text=text, anchor="w", height=40, corner_radius=8,
                          fg_color="transparent", hover_color=FIELD, text_color="#C8C8D0",
                          font=F(13), command=fn).pack(fill="x", padx=18, pady=2)

        ctk.CTkLabel(sb, text=f"v{VERSION}  |  Fabric  |  1.20.1", font=F(11),
                     text_color="#5A5A66").pack(side="bottom", pady=18)

    def field_label(self, parent, text):
        return ctk.CTkLabel(parent, text=text, font=F(11, True), text_color=MUTED, anchor="w")

    def build_main(self):
        main = ctk.CTkFrame(self, fg_color=BG, corner_radius=0)
        main.pack(side="left", fill="both", expand=True)

        # Баннер с анимированными частицами
        W, H = self.BANNER_W, self.BANNER_H
        self.banner = tk.Canvas(main, width=W, height=H, bg="#0D0A14", highlightthickness=0)
        self.banner.pack(padx=28, pady=(28, 0))
        self.particles = []
        for _ in range(36):
            x, y = random.uniform(0, W), random.uniform(0, H)
            size = random.choice((1, 2, 2, 3))
            col = random.choice(("#3B1D5E", "#5B2A91", ACCENT, "#FFFFFF", "#2A2A34"))
            item = self.banner.create_rectangle(x, y, x + size, y + size, fill=col, outline="")
            self.particles.append([item, random.uniform(0.3, 1.4), size])
        self.banner.create_text(32, 62, text="WhiteShadow Client", anchor="w",
                                fill=ACCENT_D, font=("Segoe UI", 30, "bold"))
        self.banner.create_text(29, 59, text="WhiteShadow Client", anchor="w",
                                fill="#FFFFFF", font=("Segoe UI", 30, "bold"))
        self.banner.create_text(30, 104, text="PvP-клиент  |  HUD, модули, прицел, оптимизация",
                                anchor="w", fill=MUTED, font=("Segoe UI", 12))

        # Карточка настроек
        card = ctk.CTkFrame(main, fg_color=CARD, corner_radius=14)
        card.pack(fill="x", padx=28, pady=(16, 0))
        card.grid_columnconfigure(0, weight=2)
        card.grid_columnconfigure(1, weight=3)

        self.field_label(card, "НИКНЕЙМ").grid(row=0, column=0, sticky="w", padx=20, pady=(16, 4))
        self.nick = ctk.CTkEntry(card, height=40, fg_color=FIELD, border_color="#2A2A34",
                                 border_width=1, text_color=TEXT, placeholder_text="Player")
        self.nick.insert(0, self.cfg["nick"])
        self.nick.grid(row=1, column=0, sticky="ew", padx=(20, 8))

        self.field_label(card, "ВЕРСИЯ").grid(row=0, column=1, sticky="w", padx=8, pady=(16, 4))
        self.profile = ctk.CTkOptionMenu(
            card, values=list(PROFILES), height=40, fg_color=FIELD, button_color=ACCENT_D,
            button_hover_color=ACCENT, dropdown_fg_color=CARD, dropdown_hover_color=ACCENT_D,
            text_color=TEXT, dropdown_text_color=TEXT, command=lambda _: self.save_cfg())
        self.profile.set(self.cfg["profile"])
        self.profile.grid(row=1, column=1, sticky="ew", padx=(8, 20))

        self.ram_label = self.field_label(card, "")
        self.ram_label.grid(row=2, column=0, columnspan=2, sticky="w", padx=20, pady=(14, 4))
        self.ram = ctk.CTkSlider(card, from_=2, to=16, number_of_steps=14, fg_color=FIELD,
                                 progress_color=ACCENT, button_color=ACCENT,
                                 button_hover_color="#FFFFFF", command=self.on_ram)
        self.ram.set(self.cfg["ram"])
        self.ram.grid(row=3, column=0, columnspan=2, sticky="ew", padx=20)
        self.on_ram(self.cfg["ram"])

        self.verify = ctk.CTkSwitch(card, text="Проверять и восстанавливать файлы при запуске",
                                    progress_color=ACCENT, button_color="#FFFFFF",
                                    button_hover_color="#E0E0E8", fg_color=FIELD,
                                    text_color="#C8C8D0", font=F(12))
        if self.cfg["verify"]:
            self.verify.select()
        self.verify.grid(row=4, column=0, columnspan=2, sticky="w", padx=20, pady=(14, 18))

        # Предупреждения, прогресс, статус, кнопка
        self.note = ctk.CTkLabel(main, text="", text_color=WARN, font=F(12), anchor="w",
                                 justify="left", wraplength=600)
        self.note.pack(fill="x", padx=30, pady=(8, 0))
        self.bar = ctk.CTkProgressBar(main, height=8, progress_color=ACCENT, fg_color=FIELD)
        self.bar.set(0)
        self.bar.pack(fill="x", padx=28, pady=(4, 4))
        self.status = ctk.CTkLabel(main, text="Готов к запуску", text_color=MUTED,
                                   font=F(12), anchor="w")
        self.status.pack(fill="x", padx=30)
        self.play_btn = ctk.CTkButton(main, text="ИГРАТЬ", height=54, corner_radius=12,
                                      fg_color=ACCENT_D, hover_color=ACCENT,
                                      font=F(18, True), command=self.play)
        self.play_btn.pack(fill="x", padx=28, pady=(10, 22))

    # ---- анимации
    def _set_icon(self, path):
        try:
            self.iconbitmap(path)
        except Exception:
            pass

    def center(self):
        try:
            w, h = self.winfo_width(), self.winfo_height()
            x = (self.winfo_screenwidth() - w) // 2
            y = (self.winfo_screenheight() - h) // 2
            self.geometry(f"+{max(0, x)}+{max(0, y - 20)}")
        except Exception:
            pass

    def fade_in(self, a=0.0):
        a = min(1.0, a + 0.07)
        try:
            self.attributes("-alpha", a)
        except Exception:
            return
        if a < 1.0:
            self.after(16, lambda: self.fade_in(a))

    def animate(self):
        if self.state() != "withdrawn":
            for p in self.particles:
                item, speed, size = p
                self.banner.move(item, 0, -speed)
                if self.banner.coords(item)[1] < -4:
                    x = random.uniform(0, self.BANNER_W)
                    self.banner.coords(item, x, self.BANNER_H + 2, x + size, self.BANNER_H + 2 + size)
        self.after(33, self.animate)

    # ---- настройки
    def on_ram(self, v):
        self.ram_label.configure(text=f"ОПЕРАТИВНАЯ ПАМЯТЬ:  {int(round(float(v)))} ГБ")
        self.cfg["ram"] = int(round(float(v)))

    def save_cfg(self):
        try:
            self.cfg.update(nick=self.nick.get().strip(), profile=self.profile.get(),
                            ram=int(round(self.ram.get())), verify=bool(self.verify.get()))
            GAME_DIR.mkdir(parents=True, exist_ok=True)
            CFG_FILE.write_text(json.dumps(self.cfg, indent=2, ensure_ascii=False), encoding="utf-8")
        except Exception:
            pass

    def on_close(self):
        self.save_cfg()
        self.destroy()

    # ---- очередь сообщений из потока
    def poll(self):
        try:
            while True:
                kind, val = self.q.get_nowait()
                if kind == "status":
                    self.status.configure(text=val, text_color=MUTED)
                elif kind == "ok":
                    self.status.configure(text=val, text_color=OK)
                elif kind == "error":
                    self.status.configure(text=val, text_color=DANGER)
                elif kind == "note":
                    self.note.configure(text=val)
                elif kind == "max":
                    self._max = max(1, float(val))
                elif kind == "progress":
                    self.bar.set(min(1.0, float(val) / self._max))
                elif kind == "bar":
                    self.bar.set(min(1.0, float(val)))
                elif kind == "hide":
                    self.withdraw()
                elif kind == "show":
                    self.deiconify()
                    self.lift()
                elif kind == "idle":
                    self.set_idle()
        except queue.Empty:
            pass
        self.after(50, self.poll)

    def set_idle(self):
        self.busy = False
        self.play_btn.configure(state="normal", text="ИГРАТЬ")

    # ---- запуск
    def play(self):
        if self.busy:
            return
        nick = self.nick.get().strip()
        if not re.fullmatch(r"[A-Za-z0-9_]{3,16}", nick):
            self.status.configure(text="Ник: 3-16 символов, латиница, цифры и _",
                                  text_color=DANGER)
            return
        self.save_cfg()
        self.busy = True
        self.note.configure(text="")
        self.bar.set(0)
        self.play_btn.configure(state="disabled", text="ЗАГРУЗКА...")
        threading.Thread(
            target=self.worker,
            args=(nick, PROFILES[self.profile.get()], int(round(self.ram.get())),
                  bool(self.verify.get())),
            daemon=True).start()

    def worker(self, nick, prof, ram, verify):
        q = self.q

        def tr(t):
            t = str(t)
            if t in STATUS_RU:
                return STATUS_RU[t]
            return "Загрузка файлов игры..." if t.lower().startswith("download") else t

        cb = {
            "setStatus": lambda t: q.put(("status", tr(t))),
            "setMax": lambda m: q.put(("max", m)),
            "setProgress": lambda v: q.put(("progress", v)),
        }
        try:
            GAME_DIR.mkdir(parents=True, exist_ok=True)
            d, mc = str(GAME_DIR), prof["mc"]
            ready = GAME_DIR / ".ready"
            ready.mkdir(exist_ok=True)

            if verify or not (ready / mc).exists():
                q.put(("status", f"Установка Minecraft {mc}..."))
                mll.install.install_minecraft_version(mc, d, callback=cb)
                (ready / mc).write_text("ok")

            vid = mc
            if prof["fabric"]:
                vid = self.prepare_fabric(mc, d, ready, cb, verify)
                self.ensure_mods(mc)

            options = {
                "username": nick,
                "uuid": str(uuid.uuid3(uuid.NAMESPACE_OID, "OfflinePlayer:" + nick)),
                "token": "0",
                "launcherName": "WhiteShadow",
                "launcherVersion": VERSION,
                "jvmArguments": [f"-Xmx{ram}G", "-Xms512M", "-XX:+UseG1GC"],
            }
            cmd = mll.command.get_minecraft_command(vid, d, options)

            q.put(("bar", 1.0))
            q.put(("ok", "Запуск игры..."))
            LOG_DIR.mkdir(parents=True, exist_ok=True)
            flags = 0x08000000 if os.name == "nt" else 0  # CREATE_NO_WINDOW
            with open(LOG_DIR / "game.log", "wb") as logf:
                proc = subprocess.Popen(cmd, cwd=d, stdout=logf, stderr=subprocess.STDOUT,
                                        creationflags=flags)
                try:
                    code = proc.wait(timeout=12)
                    q.put(("error", f"Игра завершилась сразу (код {code}). Откройте «Журнал запуска»."))
                    q.put(("idle", None))
                    return
                except subprocess.TimeoutExpired:
                    pass
                q.put(("ok", "Игра запущена. Приятной игры!"))
                q.put(("hide", None))
                code = proc.wait()
            q.put(("show", None))
            q.put(("status", f"Игра закрыта (код {code})"))
            q.put(("idle", None))
        except Exception as e:
            log(traceback.format_exc())
            msg = "Нет подключения к интернету или сервер недоступен." if "Connection" in type(e).__name__ \
                else f"Ошибка: {type(e).__name__}: {e}"
            q.put(("error", msg[:160]))
            q.put(("idle", None))

    def prepare_fabric(self, mc, d, ready, cb, verify):
        pat = re.compile(r"^fabric-loader-([\d.]+)-" + re.escape(mc) + r"$")

        def find():
            found = []
            for v in mll.utils.get_installed_versions(d):
                m = pat.match(version_id(v))
                if m:
                    nums = tuple(int(x) for x in m.group(1).split(".") if x.isdigit())
                    found.append((nums, version_id(v)))
            return max(found)[1] if found else None

        fid = find()
        if fid and (ready / fid).exists() and not verify:
            return fid
        if not fid:
            self.q.put(("status", "Установка Fabric..."))
            fid = mll.mod_loader.get_mod_loader("fabric").install(mc, d, callback=cb)
        mll.install.install_minecraft_version(fid, d, callback=cb)
        (ready / fid).write_text("ok")
        return fid

    def ensure_mods(self, mc):
        q = self.q
        mods = GAME_DIR / "mods"
        mods.mkdir(parents=True, exist_ok=True)

        if not any(p.name.lower().startswith("fabric-api") for p in mods.glob("*.jar")):
            q.put(("status", "Загрузка Fabric API..."))
            url = "https://api.modrinth.com/v2/project/fabric-api/version?" + urllib.parse.urlencode(
                {"game_versions": json.dumps([mc]), "loaders": json.dumps(["fabric"])})
            versions = http_json(url)
            if not versions:
                raise RuntimeError("Fabric API для этой версии не найден")
            files = versions[0]["files"]
            f = next((x for x in files if x.get("primary")), files[0])
            download(f["url"], mods / f["filename"], lambda v: q.put(("bar", v)))

        src = find_client_jar()
        if src:
            for old in mods.glob("WhiteShadowClient*.jar"):
                if old.name != src.name:
                    old.unlink()
            dst = mods / src.name
            if not dst.exists() or dst.stat().st_size != src.stat().st_size:
                shutil.copy2(src, dst)
        elif not any(mods.glob("WhiteShadowClient*.jar")):
            q.put(("note", "Мод WhiteShadow Client не найден. Положите WhiteShadowClient-*.jar "
                           "в папку mods рядом с лаунчером (или в «Папка модов»)."))


def main():
    ctk.set_appearance_mode("dark")
    App().mainloop()


if __name__ == "__main__":
    main()
