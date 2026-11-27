# 📖 ZenRewards — Documentación Completa

> **Versión:** 2.1  
> **Autor:** cuac_xd  
> **API de Minecraft:** 1.8+ (compatible con versiones modernas y legacy)  
> **Dependencias opcionales:** PlaceholderAPI  

---

## 📋 Tabla de Contenidos

1. [Descripción General](#-descripción-general)
2. [Instalación](#-instalación)
3. [Módulos del Plugin](#-módulos-del-plugin)
4. [Configuración General (config.yml)](#-configuración-general-configyml)
5. [Recompensas (rewards.yml)](#-recompensas-rewardsyml)
6. [Menú Principal de Recompensas (menus/menu.yml)](#-menú-principal-de-recompensas-menusmenuyml)
7. [Rachas de Conexión (streaks.yml)](#-rachas-de-conexión-streaksyml)
8. [Tiempo de Juego (playtime.yml)](#-tiempo-de-juego-playtimeyml)
9. [Calendarios Temáticos](#-calendarios-temáticos)
10. [Sistema de Referidos (referrals.yml)](#-sistema-de-referidos-referralsyml)
11. [Daily Gifts (daily-gifts.yml)](#-daily-gifts-daily-giftsyml)
12. [Recompensas Pendientes (Offline)](#-recompensas-pendientes-offline)
13. [Webhooks de Discord (webhooks.yml)](#-webhooks-de-discord-webhooksyml)
14. [Mensajes (messages.yml)](#-mensajes-messagesyml)
15. [Comandos](#-comandos)
16. [Permisos](#-permisos)
17. [Placeholders (PlaceholderAPI)](#-placeholders-placeholderapi)
18. [Base de Datos](#-base-de-datos)
19. [Menús GUI — Actualización en Tiempo Real](#-menús-gui--actualización-en-tiempo-real)
20. [Efectos Visuales al Reclamar](#-efectos-visuales-al-reclamar)
21. [Compatibilidad de Versiones](#-compatibilidad-de-versiones)
22. [Formato de Tiempo](#-formato-de-tiempo)
23. [Preguntas Frecuentes (FAQ)](#-preguntas-frecuentes-faq)

---

## 🌟 Descripción General

**ZenRewards** es un plugin de recompensas todo-en-uno para servidores de Minecraft que ofrece múltiples sistemas de recompensas completamente configurables y con interfaces GUI interactivas. Los módulos incluyen:

- **Recompensas configurables** — Diarias, semanales, mensuales, únicas, por rango, etc.
- **Rachas de Conexión** — Recompensas progresivas por conectarse días seguidos.
- **Tiempo de Juego** — Hitos de recompensas según el tiempo acumulado en el servidor.
- **Calendarios Temáticos** — Tipo calendario de adviento (ej. Navidad, Halloween, etc.).
- **Sistema de Referidos** — Invitaciones con recompensas para ambos jugadores + hitos.
- **Daily Gifts** — Regalos secuenciales que se desbloquean uno cada cierto tiempo.
- **Recompensas Pendientes** — Recompensas recibidas estando offline, reclamables al entrar.
- **Integración con Discord** — Webhooks configurables para notificar logros en Discord.
- **Menús con actualización en tiempo real** — Los temporizadores se actualizan sin necesidad de reabrir el menú.
- **Autocompletado de comandos** — Tab-completion inteligente en todos los comandos.
- **Soporte a consola** — Todos los comandos relevantes pueden ejecutarse desde consola.

---

## 📥 Instalación

1. Descarga el archivo `ZenRewards.jar`.
2. Colócalo en la carpeta `plugins/` de tu servidor.
3. Inicia el servidor para que se generen los archivos de configuración.
4. Edita los archivos de configuración a tu gusto en `plugins/ZenRewards/`.
5. Usa `/zr reload` para aplicar los cambios sin reiniciar.

### Dependencias Opcionales

| Plugin | Función |
|--------|---------|
| **PlaceholderAPI** | Habilita todos los placeholders de ZenRewards (`%zenrewards_...%`) |

---

## 🧩 Módulos del Plugin

Cada módulo puede activarse o desactivarse individualmente desde `config.yml`. Cuando un módulo está desactivado, sus comandos, listeners y menús quedan completamente inactivos.

```yaml
modules:
  rewards: true      # Recompensas principales (diaria, semanal, etc.)
  streak: true       # Rachas de conexión
  playtime: true     # Recompensas por tiempo de juego
  calendars: true    # Calendarios temáticos
  referrals: true    # Sistema de referidos
  daily_gifts: true  # Daily Gifts
```

---

## ⚙️ Configuración General (config.yml)

```yaml
# Toggle de módulos
modules:
  rewards: true
  streak: true
  playtime: true
  calendars: true
  referrals: true
  daily_gifts: true

# Sonidos del plugin (formato: NOMBRE_SONIDO:volumen:pitch)
sounds:
  success: "LEVEL_UP:1.0:1.2"       # Al reclamar una recompensa
  fail: "VILLAGER_NO:1.0:1.0"       # Al intentar reclamar sin cumplir requisitos
  open: "CHEST_OPEN:1.0:1.0"        # Al abrir un menú
  notify: "ORB_PICKUP:1.0:1.5"      # Notificación al conectarse

# Configuración de Base de Datos
database:
  type: "sqlite"  # Opciones: sqlite, mysql
  mysql:
    host: "localhost"
    port: 3306
    database: "zenrewards"
    username: "root"
    password: ""
    ssl: false
```

### Notas sobre Sonidos

Los sonidos utilizan **XSound** internamente, lo que significa que los nombres de los sonidos son cross-version. Usa nombres genéricos como `LEVEL_UP`, `CHEST_OPEN`, `VILLAGER_NO`, `ORB_PICKUP`, etc. y el plugin resolverá automáticamente el sonido correcto para tu versión de Minecraft.

Formato: `NOMBRE:volumen:pitch`

---

## 🎁 Recompensas (rewards.yml)

Define todas las recompensas reclamables desde el menú principal. Cada recompensa tiene un identificador único y propiedades configurables.

### Estructura de una Recompensa

```yaml
rewards:
  mi_recompensa:                              # ID único de la recompensa
    type: REPEATABLE                          # REPEATABLE o UNIQUE
    cooldown: "1d"                            # Tiempo de espera para reclamar de nuevo
    permission: "rewardsystem.claim.daily"    # Permiso requerido (opcional)
    display_item:                             # Item de previsualización
      material: DIAMOND
      name: "&fMi Recompensa"
      lore:
        - "&7Descripción de la recompensa"
    commands:                                 # Comandos ejecutados al reclamar
      - "eco give %player% 100"
    messages:                                 # Mensajes enviados al jugador
      - "%prefix%&aHas recibido tu recompensa!"
```

### Tipos de Recompensa

| Tipo | Descripción |
|------|-------------|
| `REPEATABLE` | Se puede reclamar múltiples veces. Después de reclamar, entra en cooldown. |
| `UNIQUE` | Solo se puede reclamar una vez. Nunca vuelve a estar disponible. |

### Variables en Comandos

| Variable | Descripción |
|----------|-------------|
| `%player%` | Nombre del jugador que reclama |

### Ejemplo Predeterminado

El plugin viene con las siguientes recompensas preconfiguradas:

| ID | Tipo | Cooldown | Permiso | Descripción |
|----|------|----------|---------|-------------|
| `daily_reward` | REPEATABLE | 1d | `rewardsystem.claim.daily` | +100 Coins |
| `weekly_reward` | REPEATABLE | 7d | `rewardsystem.claim.weekly` | +250 Coins |
| `monthly_reward` | REPEATABLE | 7d | `rewardsystem.claim.monthly` | +500 Coins |
| `welcome_reward` | UNIQUE | 0s | `rewardsystem.claim.starter` | +250 Coins |
| `vip_reward` | REPEATABLE | 30d | `rewardsystem.claim.vip` | +250 Coins + 1 Common Key |
| `vip_plus_reward` | REPEATABLE | 30d | `rewardsystem.claim.vip_plus` | +500 Coins + 1 Uncommon Key |
| `mvp_reward` | REPEATABLE | 30d | `rewardsystem.claim.mvp` | +750 Coins + 1 Rare Key |
| `mvp_plus_reward` | REPEATABLE | 30d | `rewardsystem.claim.mvp_plus` | +1000 Coins + 1 Epic Key |

---

## 🖥️ Menú Principal de Recompensas (menus/menu.yml)

Configura completamente el inventario GUI del menú de recompensas.

### Configuración General

```yaml
title: "&8Reward Menu"    # Título del inventario
rows: 6                   # Número de filas (1-6)

filler_item:              # Item de relleno para slots vacíos
  material: STAINED_GLASS_PANE:15
  name: " "
  lore: []
```

### Tipos de Items en el Menú

#### 1. Items de Recompensa
Cada item de recompensa tiene 3 estados visuales:

```yaml
items:
  mi_recompensa:
    slot: 21                    # Posición en el inventario (0-53)
    reward_id: "daily_reward"   # ID que coincide con rewards.yml
    
    claimable-item:             # Cuando la recompensa está disponible
      material: CHEST
      name: "&fDaily Reward &7(%status%&7)"
      lore:
        - "&eClick to claim!"
    
    cooldown-item:              # Cuando está en cooldown
      material: BEDROCK
      name: "&fDaily Reward &7(%status%&7)"
      lore:
        - "&7Remaining Time: &e%cooldown_status%"
    
    no-permission-item:         # Cuando no tiene permiso
      material: BARRIER
      name: "&cDaily Reward &7(&cNot Available&7)"
```

Para recompensas de tipo `UNIQUE`, también existe:
```yaml
    unique-claimed-item:        # Cuando ya la ha reclamado (UNIQUE)
      material: SKULL_ITEM:3
      name: "&fWelcome Reward &7(%status%&7)"
```

#### 2. Items de Opciones (Toggles)

```yaml
  toggle_notifications_item:
    slot: 48
    type: "OPTION_TOGGLE_NOTIFICATIONS"    # Tipo especial de toggle
    permission: "zenrewards.options.notifications"
    has-permission-item:
      material: BOOK
      name: "&eToggle Notifications"
      lore:
        - "&eStatus: &f%player_notify_status%"
    no-permission-item:
      material: BARRIER
      name: "&eToggle Notifications"
      lore:
        - "&cYou do not have permission to use this option."
```

Tipos de toggle disponibles:
- `OPTION_TOGGLE_NOTIFICATIONS` — Activa/desactiva notificaciones de recompensas al entrar.
- `OPTION_TOGGLE_AUTOCLAIM` — Activa/desactiva el auto-reclamo de recompensas al entrar.

#### 3. Items Personalizados (Decoración/Navegación)

```yaml
  close_menu_item:
    slot: 49
    material: BARRIER
    name: "&c&lClose Menu"
    lore:
      - "&7Click to exit."
    commands:
      - "[close]"

  hub_item:
    slot: 45
    material: ARROW
    name: "&e&lBack"
    lore:
      - "&7Return to the previous menu."
    commands:
      - "[player] menu"       # Ejecuta /menu como si el jugador lo escribiera
```

### Variables Disponibles en Items del Menú

| Variable | Descripción |
|----------|-------------|
| `%status%` | Estado de la recompensa (Claimable, Cooldown, Claimed, Locked) |
| `%cooldown_status%` | Tiempo restante del cooldown formateado |
| `%player_notify_status%` | Estado de notificaciones (Activated/Disabled) |
| `%player_autoclaim_status%` | Estado del auto-claim (Activated/Disabled) |

### Soporte de Cabezas Personalizadas

Se puede usar cabezas de jugador con texturas personalizadas:

```yaml
material: SKULL_ITEM:3
head-texture-value: "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6..."  # Textura Base64
```

### Comandos Especiales en Items

| Comando | Acción |
|---------|--------|
| `[close]` | Cierra el menú |
| `[player] comando` | Ejecuta el comando como si lo escribiera el jugador |
| `comando normal` | Se ejecuta desde consola (sin `[player]`) |

---

## 🔥 Rachas de Conexión (streaks.yml)

Recompensa a los jugadores por conectarse días consecutivos. Cada vez que un jugador se conecta, si estuvo online el día anterior, su racha incrementa. Si falla un día, la racha se reinicia a 1.

### Configuración

```yaml
# Mensaje de reclamo
claim-message: "%prefix%&aYou have claimed your streak reward for day &e{day}&a!"

# Recompensas por día
rewards:
  1:
    commands:
      - "eco give %player% 100"
    display:
      name: "&aDay 1: Iron Reward"
      lore:
        - "&7Claimed for logging in 1 day."
        - "&6+100 Coins"
  7:
    commands:
      - "eco give %player% 1000"
      - "crate give %player% common 1"
    display:
      name: "&bDay 7: Weekly Reward"
      lore:
        - "&7A full week of logging in!"
        - "&6+1000 Coins"
        - "&e+1 Common Key"
```

### Menú de Rachas (streak-menu.yml)

```yaml
title: "&8Login Streak"
rows: 4

# Slots donde se muestran los días
reward_slots:
  - 10
  - 11
  - 12
  - 13
  - 14
  - 15
  - 16

# Apariencia según estado
reward_item:
  claimable:           # Disponible para reclamar
    material: STAINED_GLASS_PANE:4  # Amarillo
    name: "&eDay {day} Reward! &a(Click to claim)"
  claimed:             # Ya reclamado
    material: STAINED_GLASS_PANE:5  # Verde
    name: "&aDay {day} - Claimed"
  locked:              # Bloqueado (día no alcanzado)
    material: STAINED_GLASS_PANE:14 # Rojo
    name: "&cDay {day} - Locked"
  unconfigured:        # Sin recompensa configurada
    material: BARRIER
    name: "&cDay {day}"
```

### Variables del Menú de Rachas

| Variable | Descripción |
|----------|-------------|
| `{day}` | Número del día |
| `{reward_name}` | Nombre de la recompensa |
| `{reward_lore}` | Lore de la recompensa |

### Cómo Funciona la Racha

1. El jugador se conecta → se compara su último login con la fecha actual.
2. Si el último login fue **ayer** → la racha incrementa en 1.
3. Si el último login fue **hoy** → no cambia.
4. Si el último login fue hace **más de 1 día** → la racha se reinicia a 1.
5. Al abrir el menú `/streak`, puede reclamar la recompensa del día correspondiente.

---

## ⏱️ Tiempo de Juego (playtime.yml)

Otorga recompensas cuando el jugador alcanza ciertos hitos de tiempo jugado acumulado en el servidor.

### Configuración

```yaml
rewards:
  "30m":                          # Hito de 30 minutos
    commands:
      - "eco give %player% 250"
    display:
      name: "&e30 Minutes Reward"
      lore:
        - "&7Granted for playing 30 minutes!"
        - "&6+250 Coins"
  "1h":                           # Hito de 1 hora
    commands:
      - "eco give %player% 500"
      - "give %player% iron_ingot 5"
    display:
      name: "&a1 Hour Reward"
      lore:
        - "&7Granted for playing 1 hour!"
  "5h":                           # Hito de 5 horas
    commands:
      - "eco give %player% 2500"
      - "crate give %player% common 2"
    display:
      name: "&b5 Hours Reward"
  "24h":                          # Hito de 24 horas
    commands:
      - "eco give %player% 10000"
      - "crate give %player% rare 1"
    display:
      name: "&d24 Hours Master Reward"
```

### Menú de Playtime (playtime-menu.yml)

```yaml
title: "&8Playtime Rewards"
rows: 4

reward_slots:
  - 10
  - 12
  - 14
  - 16

reward_item:
  claimable:
    material: STAINED_GLASS_PANE:4
    name: "&e{time} Playtime Reward! &a(Click to claim)"
  claimed:
    material: STAINED_GLASS_PANE:5
    name: "&a{time} Playtime - Claimed"
  locked:
    material: STAINED_GLASS_PANE:14
    name: "&c{time} Playtime - Locked"
    lore:
      - "&7Your Playtime: &e{player_playtime}"
```

### Variables del Menú de Playtime

| Variable | Descripción |
|----------|-------------|
| `{time}` | Hito de tiempo (ej. `30m`, `1h`, `24h`) |
| `{reward_name}` | Nombre de la recompensa |
| `{reward_lore}` | Lore de la recompensa |
| `{player_playtime}` | Tiempo de juego actual del jugador |

### Cómo se Calcula el Playtime

- Se trackea en tiempo real mientras el jugador está conectado.
- Al desconectarse, se guarda el tiempo acumulado de la sesión.
- El tiempo total es la suma de todas las sesiones anteriores más la sesión actual.

---

## 📅 Calendarios Temáticos

Permite crear calendarios tipo "Adviento" para eventos especiales. Cada día del calendario se desbloquea en una fecha específica.

### Estructura (`calendars/<nombre>.yml`)

```yaml
title: "&4&lChristmas &2&lCalendar"
rows: 4

# Si true, los jugadores pueden reclamar días pasados que no reclamaron
allow-past-claims: false

days:
  1:
    date: "2026-12-01"           # Fecha en la que se desbloquea
    commands:
      - "eco give %player% 500"
    display:
      name: "&aDay 1: Sweet Candy"
      lore:
        - "&7Merry start to the holidays!"
        - "&6+500 Coins"
  24:
    date: "2026-12-24"
    commands:
      - "eco give %player% 10000"
      - "crate give %player% legendary 2"
    display:
      name: "&bDay 24: Christmas Eve Special!"
      lore:
        - "&dMerry Christmas to all!"
        - "&6+10000 Coins"
        - "&d+2 Legendary Keys"

# Slots del menú
reward_slots:
  - 10
  - 11
  - 12
  - 16

# Apariencia de los items
reward_item:
  claimable:
    material: STAINED_GLASS_PANE:4
    name: "&e&lDay {day} Reward! &a(Click to claim)"
  claimed:
    material: STAINED_GLASS_PANE:5
    name: "&a&lDay {day} - Claimed"
  locked:
    material: STAINED_GLASS_PANE:14
    name: "&c&lDay {day} - Locked"
    lore:
      - "&7Unlocks on: &e{date}"
```

### Variables del Menú de Calendarios

| Variable | Descripción |
|----------|-------------|
| `{day}` | Número del día |
| `{date}` | Fecha de desbloqueo (yyyy-MM-dd) |
| `{reward_name}` | Nombre de la recompensa |
| `{reward_lore}` | Lore de la recompensa |

### Crear un Nuevo Calendario

1. Crea un archivo nuevo en `plugins/ZenRewards/calendars/` (ej. `halloween.yml`).
2. Sigue la misma estructura que `christmas.yml`.
3. El nombre del archivo sin extensión será el ID (ej. `halloween`).
4. Usa `/calendar halloween` para abrirlo.
5. Ejecuta `/zr reload` para cargar el nuevo calendario.

### Lógica de Desbloqueo

- Si la **fecha actual < fecha del día** → **Locked** (bloqueado).
- Si la **fecha actual == fecha del día** → **Claimable** (reclamable).
- Si la **fecha actual > fecha del día** y `allow-past-claims: true` → **Claimable**.
- Si la **fecha actual > fecha del día** y `allow-past-claims: false` → **Locked** (bloqueado permanentemente).

---

## 🤝 Sistema de Referidos (referrals.yml)

Permite que los jugadores refieran a otros y reciban recompensas tanto el referido como el referente.

### Configuración

```yaml
# Recompensas para el jugador que fue referido
referred-rewards:
  commands:
    - "eco give %player% 500"
  messages:
    - "%prefix%&aYou received &e500 Coins&a for entering a referrer!"

# Recompensas para el jugador que hizo la invitación
referrer-rewards:
  commands:
    - "eco give %player% 1000"
  messages:
    - "%prefix%&aYour friend &e%referred%&a entered you as their referrer! You received &e1000 Coins&a."

# Hitos de invitaciones acumuladas
milestones:
  3:
    commands:
      - "eco give %player% 5000"
      - "crate give %player% common 2"
    display:
      name: "&e3 Invites Milestone"
      lore:
        - "&7Refer 3 players to unlock!"
        - "&6+5000 Coins"
        - "&e+2 Common Keys"
  5:
    commands:
      - "eco give %player% 10000"
      - "crate give %player% rare 1"
    display:
      name: "&a5 Invites Milestone"
  10:
    commands:
      - "eco give %player% 25000"
      - "crate give %player% legendary 1"
    display:
      name: "&b10 Invites Master Milestone"
```

### Variables en Mensajes de Referidos

| Variable | Descripción |
|----------|-------------|
| `%player%` | Nombre del jugador actual |
| `%referred%` | Nombre del jugador referido |

### Menú de Referidos (referrals-menu.yml)

El menú muestra los hitos de invitaciones y las estadísticas del jugador.

```yaml
title: "&8Referral Milestones"
rows: 4

reward_slots:
  - 11
  - 13
  - 15

other_items:
  stats_display:
    slot: 4
    material: PAPER
    name: "&e&lYour Referral Stats"
    lore:
      - "&7Total Successful Invites: &e{player_invites}"
      - "&7Who Invited You: &e{referrer_name}"
      - ""
      - "&fInvite friends by telling them to run:"
      - "&e/referral claim %player%"
```

### Variables del Menú de Referidos

| Variable | Descripción |
|----------|-------------|
| `{count}` | Cantidad de invitaciones requeridas |
| `{player_invites}` | Invitaciones del jugador |
| `{referrer_name}` | Nombre de quien lo invitó |
| `{reward_name}` | Nombre de la recompensa del hito |
| `{reward_lore}` | Lore de la recompensa |

### Reglas de Referidos

- Un jugador **solo puede establecer un referente una vez** (no se puede cambiar).
- **No se puede auto-referir** (referirse a sí mismo).
- El referente debe haber jugado en el servidor anteriormente.
- Si el referente está **offline**, sus recompensas se guardan como **pendientes**.

---

## 🎁 Daily Gifts (daily-gifts.yml)

Sistema de regalos secuenciales que se desbloquean uno a uno. Similar a los sistemas de login rewards de otros servidores.

### Configuración

```yaml
# Cooldown entre regalo y regalo
cooldown_between_gifts: "24h"

# Cooldown global al completar TODOS los regalos (ciclo de reinicio)
cycle_cooldown: "24h"

# Regalos secuenciales
gifts:
  1:
    display_name: "&aDaily Gift #1"
    texture: "eyJ0ZXh0dXJlcyI6eyJTS0lOIj..."  # Textura de cabeza (Base64)
    commands:
      - "eco give %player% 100"
    messages:
      - "%prefix%&aYou have claimed Daily Gift #1! &7(+100 Coins)"
  2:
    display_name: "&aDaily Gift #2"
    texture: "eyJ0ZXh0dXJlcyI6eyJTS0lOIj..."
    commands:
      - "eco give %player% 150"
    messages:
      - "%prefix%&aYou have claimed Daily Gift #2! &7(+150 Coins)"
  # ... hasta 12 por defecto, pero puedes añadir más!
  12:
    display_name: "&6&lDaily Gift #12 &d&l[MEGA]"
    texture: "eyJ0ZXh0dXJlcyI6eyJTS0lOIj..."
    commands:
      - "eco give %player% 1000"
      - "crate give %player% epic_key 1"
    messages:
      - "%prefix%&d&lMEGA CLAIM! &aYou claimed the final Daily Gift #12!"
```

### Menú de Daily Gifts (menus/daily-gifts-menu.yml)

```yaml
title: "&8Daily Gifts Progression"
rows: 6

# Slots para los regalos (puedes añadir más slots si añades más regalos)
reward_slots:
  - 10
  - 11
  - 12
  - 13
  - 14
  - 15
  - 16
  - 19
  - 20
  - 21
  - 22
  - 23
  - 28
  - 29
  - 30
  - 31
  - 32
  - 33
  - 34

# Estado visual de cada regalo
gift_item:
  claimable:
    material: SKULL_ITEM:3
    name: "{display_name} &7(&aClaimable&7)"
    lore:
      - "&e▶ Click to claim!"
  claimed:
    material: SKULL_ITEM:3
    name: "{display_name} &7(&8Claimed&7)"
  cooldown:
    material: BARRIER
    name: "{display_name} &7(&eCooldown&7)"
    lore:
      - "&7Time Remaining: &f%cooldown%"
  locked:
    material: SKULL_ITEM:3
    name: "{display_name} &7(&cLocked&7)"

# Item de reloj de progreso
other_items:
  progress_clock:
    slot: 49
    material: WATCH
    name: "&e&lClaiming Progress &7(%progress%)"
    lore:
      - "&8• &7Gifts Claimed: &a%gifts_claimed% &7/ &e%total_gifts%"
      - "&8• &7Cycle Status: &fRunning"
      - ""
      - "&eNext Cooldown / Reset:"
      - " &8• &f%cooldown%"
```

### Cómo Funciona

1. El jugador empieza con 0 regalos reclamados.
2. Solo puede reclamar el siguiente regalo en la secuencia.
3. Después de reclamar un regalo, debe esperar `cooldown_between_gifts` para el siguiente.
4. Al reclamar **todos** los regalos, se inicia un `cycle_cooldown`.
5. Después del cycle_cooldown, la progresión se reinicia y puede empezar de nuevo.

### Variables del Menú de Daily Gifts

| Variable | Descripción |
|----------|-------------|
| `{display_name}` | Nombre del regalo |
| `%cooldown%` | Tiempo restante del cooldown |
| `%progress%` | Regalos reclamados / total |
| `%gifts_claimed%` | Número de regalos reclamados |
| `%total_gifts%` | Total de regalos configurados |

### Añadir Más Regalos

Para añadir más regalos al sistema:

1. Añade una nueva entrada en `daily-gifts.yml` bajo `gifts:` (ej. `13:`, `14:`, etc.).
2. Añade los slots correspondientes en `menus/daily-gifts-menu.yml` bajo `reward_slots:`.
3. Si necesitas más espacio, aumenta el valor de `rows:` en el menú.
4. Ejecuta `/zr reload` para aplicar.

---

## 📨 Recompensas Pendientes (Offline)

Cuando un jugador recibe una recompensa estando offline (por ejemplo, porque alguien lo refirió), la recompensa se guarda como **pendiente** y puede reclamarla cuando vuelva a conectarse.

### Cómo Funciona

1. Las recompensas pendientes se guardan en la base de datos.
2. Al conectarse, el jugador recibe una notificación si tiene recompensas pendientes.
3. El jugador puede ver y reclamar sus recompensas pendientes con `/rewards pending`.
4. Se abre un menú GUI mostrando todas las recompensas pendientes.
5. Al hacer click en cada una, se ejecutan los comandos asociados y se elimina de la lista.

### Notificación al Conectarse

```
[ZenRewards] You have 3 pending offline rewards! Use /rewards pending to claim them.
```

---

## 🔔 Webhooks de Discord (webhooks.yml)

Permite enviar notificaciones embebidas a un canal de Discord mediante webhooks cuando ocurren eventos en el plugin.

### Configuración

```yaml
enabled: false
webhook-url: "https://discord.com/api/webhooks/your-webhook-url"

embeds:
  streak-milestone:
    title: "🔥 Streak Milestone Reached!"
    description: "Player **%player%** has achieved a daily streak of **%streak%** days!"
    color: "#FF4500"    # Color hexadecimal
    thumbnail: "https://minotar.net/helm/%player%/100.png"
    fields:
      - name: "Player"
        value: "%player%"
        inline: true
      - name: "Current Streak"
        value: "%streak% Days"
        inline: true
    footer:
      text: "ZenRewards system"
      icon-url: ""

  reward-claim:
    title: "🎁 Reward Claimed!"
    description: "Player **%player%** claimed the reward **%reward%**!"
    color: "#32CD32"

  playtime-milestone:
    title: "⏱️ Playtime Milestone Unlocked!"
    description: "Player **%player%** has unlocked the playtime milestone for **%time%**!"
    color: "#1E90FF"

  referral-claim:
    title: "🤝 New Referral Registered!"
    description: "Player **%player%** has set **%referrer%** as their inviter!"
    color: "#DA70D6"
```

### Variables de los Webhooks

| Evento | Variables Disponibles |
|--------|----------------------|
| `streak-milestone` | `%player%`, `%streak%` |
| `reward-claim` | `%player%`, `%reward%` |
| `playtime-milestone` | `%player%`, `%time%` |
| `referral-claim` | `%player%`, `%referrer%` |

### Personalización de Embeds

Cada embed soporta:
- `title` — Título del embed
- `description` — Descripción con markdown de Discord
- `color` — Color hexadecimal (ej. `"#FF4500"`)
- `thumbnail` — URL de imagen en miniatura
- `fields` — Lista de campos con `name`, `value`, e `inline`
- `footer` — Texto e icono del pie

---

## 💬 Mensajes (messages.yml)

Todos los mensajes del plugin son completamente configurables con soporte para códigos de color `&`.

### Estructura

```yaml
# Prefijo global
prefix: "&e&lZenRewards &8» &r"

# Textos para la variable %status% en los menús
reward-status:
  available: "&aClaimable"
  cooldown: "&eCooldown"
  claimed: "&aClaimed"
  no_permission: "&cLocked"

# Textos para variables de menú
menu-variables:
  status-enabled: "&aActivated"
  status-disabled: "&cDisabled"

# Textos para placeholders
placeholder-outputs:
  ready: "&aReady"
  claimed: "&cClaimed"
  invalid_reward: "&cInvalid Reward"

# Mensajes del sistema
no-permission: "%prefix%&cYou don't have permission to execute this command."
player-only-command: "&cThis command can only be executed by a player."
reload-success: "%prefix%&aZenRewards configuration has been reloaded!"
player-not-found: "%prefix%&cPlayer not found."
reward-reset: "%prefix%&aYou have reset the reward '&e{reward}&a' for {player}."
all-rewards-reset: "%prefix%&aYou have reset all rewards for {player}."
reward-not-found: "%prefix%&cThe reward '{reward}' does not exist."
autoclaim-summary: "%prefix%&aYou have automatically claimed &e{count} &arewards."

# Mensajes de toggles
notifications-on: "%prefix%&aYou have enabled reward notifications."
notifications-off: "%prefix%&cYou have disabled reward notifications."
autoclaim-on: "%prefix%&aYou have enabled auto-claim for rewards."
autoclaim-off: "%prefix%&cYou have disabled auto-claim for rewards."

# Notificación al entrar
join-notification: "%prefix%&eYou have rewards &a%zenrewards_claimable_count% &eavailable to claim! Use &a/rewards&e."

# Mensajes de reclamo
reward-no-permission: "%prefix%&cYou don't have permission to claim this reward."
reward-on-cooldown: "%prefix%&cThis reward is still on cooldown."
reward-unique-claimed: "%prefix%&cYou have already claimed this unique reward."

# Playtime
feature-disabled: "%prefix%&cThis feature is currently disabled by the server administrator."
playtime-claimed: "%prefix%&aYou have claimed the playtime reward for &e{time}&a!"
playtime-not-enough: "%prefix%&cYou do not have enough playtime. You need &e{time}&c."
playtime-already-claimed: "%prefix%&cYou have already claimed this playtime reward."

# Calendarios
calendar-claimed: "%prefix%&aYou have claimed the reward for &eDay {day}&a from the &e{calendar}&a calendar!"
calendar-locked: "%prefix%&cThis day is locked. You can only claim it on &e{date}&c."
calendar-already-claimed: "%prefix%&cYou have already claimed this calendar day."
calendar-not-found: "%prefix%&cCalendar '{calendar}' not found."

# Referidos
referral-claimed: "%prefix%&aYou have successfully marked &e{player}&a as your referrer!"
referral-claimed-both: "%prefix%&aYou referred &e{player}&a! Both of you received rewards."
referral-invalid-self: "%prefix%&cYou cannot refer yourself!"
referral-already-claimed: "%prefix%&cYou have already entered a referrer."
referral-not-found: "%prefix%&cThat player has never played on this server before."
referral-milestone-claimed: "%prefix%&aYou have successfully claimed the &e{count} Invites milestone reward&a!"
referral-milestone-already: "%prefix%&cYou have already claimed this milestone reward."
referral-milestone-not-enough: "%prefix%&cYou need &e{needed} invites&c. Current: &e{current}&c."

# Ayuda
referrals-help-header: "&6--- Referrals Help ---"
referrals-help-claim: "&e/referral claim <player> &7- Set the player who invited you."
referrals-help-gui: "&e/referral gui &7- Open invitations milestones GUI."
admin-help-header: "&6--- ZenRewards Admin Commands ---"
admin-help-reload: "&e/zr reload &7- Reloads the configuration files."
admin-help-reset: "&e/zr reset <player> <id|all> &7- Resets rewards."
admin-help-migrate: "&e/zr migrate <sqlite|mysql> &7- Migrates database."
admin-usage-reset: "%prefix%&cUsage: /zr reset <player> <reward_id|all>"
```

---

## 📝 Comandos

### Comandos de Jugador

| Comando | Aliases | Descripción | Soporte Consola |
|---------|---------|-------------|:---------------:|
| `/rewards` | `/recompensa`, `/reward`, `/recompensas` | Abre el menú principal de recompensas | ❌ |
| `/rewards pending` | — | Abre el menú de recompensas pendientes (offline) | ❌ |
| `/streak` | `/racha` | Abre el menú de rachas de conexión | ✅* |
| `/playtime` | `/tiempodejuego` | Abre el menú de tiempo de juego | ✅* |
| `/calendar <nombre>` | `/calendario <nombre>` | Abre el menú de un calendario temático | ✅* |
| `/referral claim <jugador>` | `/referido claim`, `/refer claim` | Establece quién te invitó | ✅* |
| `/referral gui` | `/referral menu`, `/referral stats` | Abre el menú de hitos de referidos | ❌ |
| `/dailygifts` | `/gifts`, `/regalos` | Abre el menú de Daily Gifts | ❌ |
| `/dailygifts claim` | — | Reclama el siguiente regalo disponible | ❌ |

> \* **Soporte de Consola:** Estos comandos tienen variantes especiales para consola que permiten ejecutar acciones en nombre de un jugador.

### Comandos de Consola

| Comando | Descripción |
|---------|-------------|
| `/streak claim <jugador> <día>` | Reclama la recompensa de racha del día X para un jugador |
| `/playtime claim <jugador> <milestone>` | Reclama un hito de playtime para un jugador |
| `/calendar claim <jugador> <calendario> <día>` | Reclama un día de calendario para un jugador |
| `/referral claim <referido> <referente>` | Registra un referido desde consola |

### Comandos de Administrador

| Comando | Aliases | Descripción | Permiso |
|---------|---------|-------------|---------|
| `/zr reload` | `/zenrewards reload` | Recarga todos los archivos de configuración | `zenrewards.admin` |
| `/zr reset <jugador> <id\|all>` | — | Reinicia cooldowns de recompensas de un jugador | `zenrewards.admin` |
| `/zr migrate <sqlite\|mysql>` | — | Migra la base de datos entre tipos | `zenrewards.admin` |

### Autocompletado (Tab Completion)

Todos los comandos incluyen autocompletado inteligente:

- `/zr` → `reload`, `reset`, `migrate`
- `/zr reset` → nombres de jugadores
- `/zr reset <jugador>` → `all` + IDs de recompensas
- `/zr migrate` → `sqlite`, `mysql`
- `/calendar` → `claim` + nombres de calendarios cargados
- `/referral` → `claim`, `gui`
- `/referral claim` → nombres de jugadores online
- `/streak claim` → nombres de jugadores + números de día
- `/playtime claim` → nombres de jugadores + hitos configurados
- `/rewards` → `pending`
- `/dailygifts` → `claim`

---

## 🔐 Permisos

| Permiso | Descripción | Default |
|---------|-------------|---------|
| `zenrewards.admin` | Acceso a comandos admin (`/zr reload`, `/zr reset`, `/zr migrate`) | OP |
| `zenrewards.use` | Permite abrir el menú `/rewards` | true |
| `zenrewards.options.notifications` | Permite usar el toggle de notificaciones | — |
| `zenrewards.options.autoclaim` | Permite usar el toggle de auto-claim | — |
| `rewardsystem.claim.<reward>` | Permiso para reclamar una recompensa específica | — |

> **Nota:** Los permisos de recompensa (`rewardsystem.claim.*`) son completamente configurables. El administrador define el permiso en `rewards.yml` y puede usar cualquier nodo de permiso que desee.

---

## 📊 Placeholders (PlaceholderAPI)

Requiere **PlaceholderAPI** instalado. Todos los placeholders se registran bajo el identificador `zenrewards`.

### Placeholders Disponibles

| Placeholder | Descripción | Ejemplo de Salida |
|-------------|-------------|-------------------|
| `%zenrewards_streak_current%` | Racha de conexión actual del jugador | `5` |
| `%zenrewards_claimable_count%` | Cantidad de recompensas reclamables | `3` |
| `%zenrewards_playtime_current%` | Tiempo de juego total formateado | `2h 30m 15s` |
| `%zenrewards_playtime_status_<id>%` | Estado de un hito de playtime | `Claimable` / `Claimed` / `Locked` |
| `%zenrewards_referrals_count%` | Total de referidos exitosos | `7` |
| `%zenrewards_referrer%` | Nombre de quien invitó al jugador | `Steve` / `None` |
| `%zenrewards_referrer_name%` | Nombre de quien invitó (alias) | `Steve` / `None` |
| `%zenrewards_cooldown_<id>%` | Tiempo restante del cooldown de una recompensa | `23h 15m` / `Ready` / `Claimed` |
| `%zenrewards_status_<id>%` | Estado actual de una recompensa | `Claimable` / `Cooldown` / `Claimed` / `Locked` |
| `%zenrewards_pending_count%` | Cantidad de recompensas pendientes (offline) | `2` |
| `%zenrewards_has_pending%` | Si tiene recompensas pendientes | `Activated` / `Disabled` |
| `%zenrewards_calendar_claimed_<cal>_<day>%` | Si reclamó un día de calendario | `true` / `false` |

### Uso en ScoreBoards/Hologramas

```
Racha: %zenrewards_streak_current% días
Playtime: %zenrewards_playtime_current%
Referidos: %zenrewards_referrals_count%
Recompensas Disponibles: %zenrewards_claimable_count%
```

---

## 🗄️ Base de Datos

ZenRewards soporta **SQLite** y **MySQL** con connection pooling vía **HikariCP**.

### Tablas

| Tabla | Descripción |
|-------|-------------|
| `zenrewards_player_data` | Datos del jugador (racha, playtime, login, opciones) |
| `zenrewards_cooldowns` | Cooldowns de cada recompensa por jugador |
| `zenrewards_claimed_calendars` | Días de calendario reclamados |
| `zenrewards_referrals` | Relaciones de referidos |
| `zenrewards_pending_rewards` | Recompensas pendientes (offline) |
| `zenrewards_daily_gifts` | Estado de Daily Gifts por jugador |

### Migración de Base de Datos

Para migrar entre SQLite y MySQL:

```
/zr migrate mysql     # Migra de SQLite a MySQL
/zr migrate sqlite    # Migra de MySQL a SQLite
```

Después de la migración:
1. Actualiza `database.type` en `config.yml`.
2. Ejecuta `/zr reload` o reinicia el servidor.

> **Importante:** La migración se ejecuta de forma asíncrona para no afectar el rendimiento del servidor.

---

## 🔄 Menús GUI — Actualización en Tiempo Real

Los menús de ZenRewards se actualizan **en tiempo real** sin necesidad de cerrar y reabrir el inventario:

### Características

- **Temporizadores dinámicos** — Los cooldowns (ej. `23h 15m 30s`) se actualizan cada segundo mientras el menú está abierto.
- **Estado en vivo** — Si una recompensa pasa de "Cooldown" a "Claimable" mientras el menú está abierto, el item cambia automáticamente.
- **Reclamo sin parpadeo** — Al reclamar una recompensa, el item se actualiza instantáneamente sin recargar todo el menú.
- **Menús soportados:**
  - Menú Principal de Recompensas
  - Menú de Rachas
  - Menú de Playtime
  - Menú de Calendarios
  - Menú de Referidos
  - Menú de Daily Gifts
  - Menú de Pendientes

### Implementación Técnica

Los menús usan un `MenuUpdateTask` (BukkitRunnable) que se ejecuta cada segundo y actualiza dinámicamente los contenidos del inventario abierto. Al cerrar el menú, la tarea se cancela automáticamente.

---

## ✨ Efectos Visuales al Reclamar

Cuando un jugador reclama una recompensa, se reproducen efectos visuales premium:

- **Fuegos artificiales** — Se lanza un firework con colores aleatorios.
- **Partículas** — Efecto de partículas alrededor del jugador.
- **Título en pantalla** — Título grande con el nombre de la recompensa.
- **ActionBar** — Mensaje en la barra de acción.
- **Sonido** — Se reproduce el sonido configurado en `sounds.success`.

Los efectos se aplican a todas las recompensas: rewards, streaks, playtime, calendars, referrals y daily gifts.

---

## 🔧 Compatibilidad de Versiones

ZenRewards es compatible con Minecraft **1.8** hasta las versiones más recientes gracias a su sistema de **VersionAdapter**:

| Característica | 1.8 - 1.12 (Legacy) | 1.13+ (Modern) |
|----------------|:--------------------:|:---------------:|
| Materiales con data value | `STAINED_GLASS_PANE:15` | `BLACK_STAINED_GLASS_PANE` |
| Cabezas de jugador | `SKULL_ITEM:3` | `PLAYER_HEAD` |
| Sonidos (XSound) | ✅ | ✅ |
| PlaceholderAPI | ✅ | ✅ |

> **Nota:** Se recomienda usar el formato legacy (`MATERIAL:data`) ya que el plugin los traduce automáticamente a la versión correcta del servidor.

---

## ⏰ Formato de Tiempo

ZenRewards usa un formato de tiempo simple y legible:

| Sufijo | Significado | Ejemplo |
|--------|-------------|---------|
| `s` | Segundos | `30s` = 30 segundos |
| `m` | Minutos | `15m` = 15 minutos |
| `h` | Horas | `1h` = 1 hora |
| `d` | Días | `7d` = 7 días |

Se puede usar en:
- Cooldowns de recompensas (`rewards.yml`)
- Hitos de playtime (`playtime.yml`)
- Cooldown de Daily Gifts (`daily-gifts.yml`)
- Cualquier campo que acepte tiempo

Salida formateada: `2d 5h 30m 15s`

---

## ❓ Preguntas Frecuentes (FAQ)

### ¿Cómo añado una nueva recompensa?

1. Defínela en `rewards.yml` con un ID único.
2. Añade un item en `menus/menu.yml` con el `reward_id` correspondiente.
3. Ejecuta `/zr reload`.

### ¿Cómo cambio el tamaño del menú?

Modifica el valor `rows` en el archivo de menú correspondiente (1-6 filas, cada fila tiene 9 slots).

### ¿Puedo tener más de un calendario activo?

Sí. Cada archivo `.yml` en `plugins/ZenRewards/calendars/` se carga como un calendario independiente. Usa `/calendar <nombre>` para abrir cada uno.

### ¿Qué pasa si un jugador reclama un referido estando offline?

Las recompensas se guardan como "pendientes" en la base de datos. Al conectarse, recibirá una notificación y podrá reclamarlas desde `/rewards pending`.

### ¿Puedo usar el plugin sin PlaceholderAPI?

Sí. El plugin funciona completamente sin PlaceholderAPI, pero los placeholders `%zenrewards_...%` no estarán disponibles para otros plugins/scoreboards.

### ¿Cómo reinicio la racha de un jugador?

Usa `/zr reset <jugador> all` para reiniciar todos los datos, o modifica directamente la base de datos.

### ¿Los Daily Gifts se reinician automáticamente?

Sí. Después de reclamar todos los regalos, se espera el `cycle_cooldown` configurado y luego el progreso se reinicia automáticamente a 0.

### ¿Puedo añadir más de 12 Daily Gifts?

Sí. Simplemente añade más entradas en `daily-gifts.yml` (ej. `13:`, `14:`, etc.) y añade los slots correspondientes en `menus/daily-gifts-menu.yml`. Si necesitas más espacio, aumenta el número de `rows`.

### ¿Es seguro migrar de SQLite a MySQL en un servidor activo?

La migración se ejecuta de forma asíncrona. Es seguro ejecutarla con el servidor activo, pero se recomienda hacerlo con pocos jugadores online como precaución.

---

## 📁 Estructura de Archivos

```
plugins/ZenRewards/
├── config.yml                    # Configuración general, módulos, sonidos, DB
├── rewards.yml                   # Definición de recompensas
├── messages.yml                  # Todos los mensajes del plugin
├── streaks.yml                   # Recompensas de rachas
├── playtime.yml                  # Hitos de tiempo de juego
├── referrals.yml                 # Sistema de referidos
├── daily-gifts.yml               # Configuración de Daily Gifts
├── webhooks.yml                  # Webhooks de Discord
├── menus/
│   ├── menu.yml                  # Menú principal de recompensas
│   ├── streak-menu.yml           # Menú de rachas
│   ├── playtime-menu.yml         # Menú de playtime
│   ├── referrals-menu.yml        # Menú de referidos
│   └── daily-gifts-menu.yml      # Menú de Daily Gifts
├── calendars/
│   └── christmas.yml             # Calendario de Navidad (ejemplo)
└── zenrewards.db                 # Base de datos SQLite (si se usa)
```

---

*Documentación generada para ZenRewards v2.1 — Todos los derechos reservados © cuac_xd*
