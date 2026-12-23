import Phaser from 'phaser';
import { stick } from '../touchControls';
import { audio } from '../audio';
import { BALANCE, isFastMode, isTestMode, runLengthSec } from '../logic/balance';
import { isFloor, nearestFloor, pickSpawnTile, TILE, type CaveMap, type TilePos } from '../logic/cave';
import { generateCave, parseSeed } from '../logic/caveGen';
import { AWAKE, awakeMult, BOSS_LAYER, enemyStats, isAwakeUnlocked, frontArmorFactor, isBossKind, LAYER_IDS, LAYERS, type BossKind, type LayerId } from '../logic/layers';
import { beamEnd, beamHits, canGrowPillar, pickPillarTiles } from '../logic/queen';
import { BOSS_PATH_RADIUS, distanceField, segmentClear, shotClear, steerTarget } from '../logic/flowfield';
import { bonusOre, dangerMult, isClassUnlocked, powerMult } from '../logic/prestige';
import { depthBosses, depthLengthSec, depthMult, ENDLESS, isEndlessUnlocked, rageLevel, rageMult } from '../logic/endless';
import { ExtractProgress, MiningProgress, OreRespawner, lootAfterDeath } from '../logic/loot';
import { createRng, type Rng } from '../logic/rng';
import { Spawner, type EnemyKind } from '../logic/spawner';
import { absorb, baseStats, damageTaken, situationMult, weaponDamageMult, type ClassId, type PlayerStats } from '../logic/stats';
import { Dash, dashCooldown } from '../logic/dash';
import { gearBonus } from '../logic/factory';
import { host } from './host';
import { BugPack } from './BugPack';
import { Flamethrower } from './Flamethrower';
import { GlutCave } from './GlutCave';
import { MagnetCave } from './MagnetCave';
import { Urnest } from './Urnest';
import { MineBot } from './MineBot';
import { rescues } from '../logic/roboterwerk';
import { RunLook } from './RunLook';
import { applyModules, startCards } from '../logic/modules';
import { LightningGun } from './LightningGun';
import { nearest, withinRadius } from '../logic/targeting';
import { planTurret } from '../logic/turrets';
import { applySkills, isLayerUnlocked, startUpgrades } from '../logic/skills';
import { droneSlot } from '../logic/droneOrbit';
import { applyUpgrade, volleyOffsets, droneCount, grenadeRadius, grenadesPerThrow, shotsPerVolley, type UpgradeId } from '../logic/upgrades';
import { T } from '../texts/de';
import { COLORS } from './style';
import { XpTracker } from '../logic/xp';
import type { RunResult } from './ResultScene';

export interface RunState {
  stats: PlayerStats;
  hp: number;
  xp: XpTracker;
  ore: number;
  /** Seltener Rohstoff der Schicht: Leuchterz, Glutstein, Magneterz oder Bernstein. */
  glow: number;
  owned: Partial<Record<UpgradeId, number>>;
  timeSec: number;
  kills: number;
}

const KILL_TINT: Record<EnemyKind, number> = {
  schwaermer: 0xff8a3d, spucker: 0xb45cff, boss: 0xff8a3d, panzerkaefer: 0x7f8cff, splitterflieger: 0x7ff0ff, koenigin: 0x7ff0ff,
  glutkaefer: 0xff7a2b, springer: 0xff5a2b, glutwurm: 0xffb03a,
  rollassel: 0xa3b1c0, kugelfaenger: 0x5f86d0, eisenkoloss: 0xc56a4a,
  brutnest: 0xffb52e, teiler: 0xe98abb, teilerling: 0xf3a3cb, amme: 0x8be0a4, urmutter: 0xe275b5,
};

export const ENEMY_RADIUS: Record<EnemyKind, number> = { schwaermer: 11, spucker: 13, boss: 40, panzerkaefer: 16, splitterflieger: 9, koenigin: 44, glutkaefer: 17, springer: 14, glutwurm: 42, rollassel: 17, kugelfaenger: 16, eisenkoloss: 42, brutnest: 30, teiler: 18, teilerling: 8, amme: 14, urmutter: 42 };

/** Diese Gegner lassen sich von zahmen Käfern aufhalten. */
const LURED: EnemyKind[] = ['schwaermer', 'panzerkaefer', 'glutkaefer', 'rollassel', 'kugelfaenger', 'teiler', 'teilerling'];
/** Diese Bilder schauen nach rechts und drehen sich in die Laufrichtung. */
const TURNS: EnemyKind[] = ['schwaermer', 'panzerkaefer', 'glutkaefer', 'springer', 'rollassel', 'kugelfaenger', 'eisenkoloss', 'teiler', 'teilerling', 'amme', 'urmutter'];

export class Enemy extends Phaser.Physics.Arcade.Sprite {
  kind!: EnemyKind;
  hp = 0;
  maxHp = 0;
  shotMs = 0;
  laserHitAt = 0;
  steer: { x: number; y: number } | null = null;
  steerAt = 0;
  strafeDir = 1;
  strafeAt = 0;
  /** Werte nach Schicht-Faktoren. */
  speed = 0;
  contactDps = 0;
  xpValue = 0;
  /** Laufrichtung (Bogenmaß), für den Panzer der Käfer. */
  facing = 0;
  /** Laufbild (nur Darstellung). */
  look = Math.random() * 4;
  /** Frostmunition und Druckwelle: Bremsung und Betäubung bis zu dieser Spielzeit. */
  slow = 0;
  slowUntil = 0;
  stunUntil = 0;
  /** Säurebiss: nimmt bis zu dieser Spielzeit mehr Schaden. */
  acidTaken = 0;
  acidUntil = 0;
  /** Boss: Spielzeit beim Erscheinen, Wutstufe und ihr Schadensfaktor. */
  bornAt = 0;
  rage = 0;
  rageDmg = 1;
  /** Brennt bis zu dieser Spielzeit. */
  burnUntil = 0;
  /** In der Luft oder unter der Erde: nichts trifft ihn, er berührt niemanden. */
  hidden = false;
}

/** age zählt nur Spielzeit (steht bei Pause still); life = Lebensdauer in ms */
type Shot = Phaser.Physics.Arcade.Image & { damage: number; age: number; life: number; sid: number; pierce: number; hit?: Set<Enemy>; bounces: number; slow: number; from?: Enemy };
/** Glut am Boden (Glutboden). */
interface Ember { x: number; y: number; radius: number; until: number; img: Phaser.GameObjects.Image }
let shotSeq = 0;

interface Turret { tile: TilePos; base: Phaser.GameObjects.Image; gun: Phaser.GameObjects.Image; hp: number; maxHp: number; cooldown: number; since: number }
interface Drone { img: Phaser.GameObjects.Image; cooldown: number }

/** Was beim Tieferfahren in die nächste Höhle mitkommt. */
interface Carry {
  state: RunState;
  depth: number;
  danger: number;
  awake: boolean;
  runId: number;
  secondChance: boolean;
  shield: number;
  veinsMined: number;
  newRecord: boolean;
  /** Größe des Käferrudels. */
  bugs: number;
  /** Hat der Grubenroboter in diesem Einsatz schon gerettet? */
  rescued: boolean;
}

export class RunScene extends Phaser.Scene {
  state!: RunState;
  map!: CaveMap;
  runSec = 600;
  player!: Phaser.Physics.Arcade.Sprite;
  enemies!: Phaser.Physics.Arcade.Group;
  bullets!: Phaser.Physics.Arcade.Group;
  acid!: Phaser.Physics.Arcade.Group;
  gems: Phaser.GameObjects.Image[] = [];
  /** Lebende Bosse; ab Tiefe 5 sind es zwei. */
  bosses: Enemy[] = [];
  /** 0 = normaler Einsatz, danach die Tiefe im Endlosmodus. */
  depth = 0;
  /** Alle Bosse besiegt: nichts trifft mehr, gleich kommt „hoch oder tiefer“. */
  private depthDone = false;
  private depthStart = 0;
  private newRecord = false;
  rng!: Rng;
  private spawner!: Spawner;
  private keys!: Record<'up' | 'down' | 'left' | 'right' | 'w' | 'a' | 's' | 'd', Phaser.Input.Keyboard.Key>;
  private field!: Int32Array;
  private fieldTile: TilePos = { x: -1, y: -1 };
  private fireMs = 0;
  private ended = false;
  moving = false;
  pendingLevels = 0;
  private turrets: Turret[] = [];
  private lasers: Phaser.GameObjects.Image[] = [];
  private laserAngle = 0;
  private drones: Drone[] = [];
  veins: { tile: TilePos; img: Phaser.GameObjects.Image }[] = [];
  private mining = new MiningProgress();
  private grenadeMs = 0;
  private thornsMs = 0;
  private adrenalineUntil = 0;
  private dashHit = new Set<Enemy>();
  thornHits = 0;
  grenadesThrown = 0;
  /** Klassen-Boni: Laufzeitwerte dieses Einsatzes. */
  shield = 0;
  veinsMined = 0;
  private near = 0;
  private rushUntil = 0;
  private stompMs = 0;
  private emberMs = 0;
  private embers: Ember[] = [];
  private ramSavedMs = 0;
  private oreRespawn = new OreRespawner();
  private miningVein: TilePos | null = null;
  private extract = new ExtractProgress();
  private elevatorPos = { x: 0, y: 0 };
  private ring!: Phaser.GameObjects.Graphics;
  invincible = false;

  constructor() { super('run'); }

  classId: ClassId = 'soldat';
  /** Schadensfaktor der Hauptwaffe aus der Waffen-Stufe der Fabrik. */
  gearDamage = 1;
  runId = 0;
  /** Gefahrenstufe dieses Einsatzes und Schadensfaktor der Sternenkraft. */
  danger = 0;
  /** Wache Höhle gewählt (nur Schicht 1). */
  awake = false;
  private starPower = 1;
  /** Zweite Chance: noch übrig, und bis wann (Spielzeit) danach nichts trifft. */
  private secondChance = false;
  private safeUntil = 0;
  dash!: Dash;
  look!: RunLook;
  /** Rudel des Käferzähmers, sonst null. */
  pack: BugPack | null = null;
  /** Flammenwerfer des Brenners, sonst null. */
  flame: Flamethrower | null = null;
  /** Lava, Geysire und Glutwurm, nur in Schicht 3. */
  glut: GlutCave | null = null;
  /** Magnetfelsen, Rollasseln und Eisenkoloss, nur in Schicht 4. */
  magnet: MagnetCave | null = null;
  /** Brutnester und Urmutter, nur in Schicht 5. */
  urnest: Urnest | null = null;
  /** Grubenroboter aus dem Roboterwerk, sonst null. */
  bot: MineBot | null = null;
  private rescued = false;
  private rescueUntil = 0;
  /** Kettenblitz des Blitzwerfers, sonst null. */
  lightning: LightningGun | null = null;

  /** Aktuelle Schicht und Seed der Höhle. */
  layer: LayerId = 1;
  seed = 0;

  create(init?: { classId?: ClassId; layer?: LayerId; awake?: boolean; carry?: Carry }) {
    const carry = init?.carry;
    const cls = init?.classId ?? 'soldat';
    this.classId = isClassUnlocked(host().prestige, cls) ? cls : 'soldat';
    this.pack = null;
    this.flame = null;
    this.glut = null;
    this.magnet = null;
    this.urnest = null;
    this.bot = null;
    this.rescued = carry?.rescued ?? false;
    this.rescueUntil = 0;
    this.lightning = null;
    const test = isTestMode(window.location.search);
    const asked = Number(new URLSearchParams(window.location.search).get('schicht'));
    const forced = test && asked !== 1 ? LAYER_IDS.find((l) => l === asked) ?? null : null;
    const wanted = forced ?? init?.layer ?? 1;
    this.layer = forced || isLayerUnlocked(host().progress, wanted) ? wanted : 1;
    this.awake = carry?.awake ?? (!!init?.awake && this.layer === AWAKE.layer && isAwakeUnlocked(host().progress.bossesBeaten));
    this.ended = false;
    this.gems = [];
    this.bosses = [];
    this.depth = carry?.depth ?? 0;
    this.depthDone = false;
    this.depthStart = carry?.state.timeSec ?? 0;
    this.newRecord = carry?.newRecord ?? false;
    this.fireMs = 0;
    this.fieldTile = { x: -1, y: -1 };
    this.pendingLevels = 0;
    this.turrets = [];
    this.lasers = [];
    this.drones = [];
    this.veins = [];
    this.grenadeMs = 0;
    this.grenadesThrown = 0;
    this.thornsMs = 0;
    this.thornHits = 0;
    this.adrenalineUntil = 0;
    this.dashHit = new Set();
    this.shield = carry?.shield ?? 0;
    this.veinsMined = carry?.veinsMined ?? 0;
    this.near = 0;
    this.rushUntil = 0;
    this.stompMs = 0;
    this.emberMs = 0;
    this.embers = [];
    this.ramSavedMs = 0;
    this.oreRespawn = new OreRespawner();
    this.miningVein = null;
    this.extract = new ExtractProgress();
    this.invincible = false;
    this.warnings = 0;
    this.swarmFliers = 0;
    this.pillars = [];
    this.pillarsGone = 0;
    this.beams = 0;
    this.pillarMs = 0;
    this.beamMs = 0;
    this.aimLine = null;
    const fast = isFastMode(window.location.search);
    this.runSec = this.depth > 0 ? depthLengthSec(fast) : runLengthSec(fast);
    const fixedSeed = test ? parseSeed(window.location.search) : null;
    this.seed = fixedSeed !== null ? fixedSeed + this.depth : Date.now() & 0x7fffffff;
    this.rng = createRng(this.seed ^ 0x5eed);
    this.spawner = new Spawner(this.rng, this.runSec, this.layer, this.depth > 0 ? ENDLESS.waveFrom : this.awake ? AWAKE.waveFrom : 0, depthBosses(this.layer, this.depth));
    this.map = generateCave(LAYERS[this.layer].cave, this.seed);
    const stats = carry?.state.stats ?? applySkills(baseStats(this.classId), this.classId, host().progress.bought[this.classId]);
    const gear = gearBonus(host().factory.tiers);
    const { modules, fitted } = host().factory;
    if (!carry) {
      stats.maxHp += gear.hpBonus;
      applyModules(stats, modules, fitted);
      this.pendingLevels = startCards(modules, fitted);
    }
    const pr = host().prestige;
    this.danger = carry?.danger ?? pr.danger;
    this.starPower = powerMult(pr);
    this.secondChance = carry?.secondChance ?? pr.bought.includes('zweiteChance');
    this.safeUntil = 0;
    if (!carry) stats.maxHp = Math.round(stats.maxHp * this.starPower);
    this.gearDamage = gear.damageMult;
    this.runId = carry?.runId ?? host().nextRunId();
    host().save();
    this.dash = new Dash(dashCooldown(stats.dashCooldownMult, host().factory.boots), BALANCE.dash.durationMs);
    this.mining = new MiningProgress(BALANCE.ore.mineSeconds / stats.mineSpeedMult);
    const owned = startUpgrades(this.classId, host().progress.bought[this.classId]);
    this.state = carry?.state ?? { stats, hp: stats.maxHp, xp: new XpTracker(), ore: 0, glow: 0, owned, timeSec: 0, kills: 0 };

    // Karte
    const data: number[][] = this.map.tiles.map((row) => row.map((t) => (t === 'wall' ? 2 : t === 'lava' ? 3 : this.rng() < 0.18 ? 1 : 0)));
    // 4 = Boden unter einem Magnetfelsen: sieht aus wie Boden, hält aber auf wie eine Wand
    for (const t of this.map.magnets ?? []) data[t.y][t.x] = 4;
    const tm = this.make.tilemap({ data, tileWidth: TILE, tileHeight: TILE });
    // nur für die Zusammenstöße, zu sehen ist das Gelände aus RunLook
    const tileset = tm.addTilesetImage('tiles', 'tiles', TILE, TILE, 0, 0)!;
    const layer = tm.createLayer(0, tileset, 0, 0) as Phaser.Tilemaps.TilemapLayer;
    // 3 = Lava: hält nur Gegner und Käfer auf
    layer.setCollision([2, 3, 4]);
    const wallOnly = (_o: unknown, t: unknown) => (t as Phaser.Tilemaps.Tile).index !== 3;
    this.wallLayer = layer;
    // die Felder gelten nur für die Regeln, das Bild malt RunLook
    layer.setVisible(false);
    const worldW = this.map.width * TILE, worldH = this.map.height * TILE;
    this.physics.world.setBounds(0, 0, worldW, worldH);
    // Dash (~19 px je Schritt) darf nicht durch Wände rutschen; Phaser erkennt sonst nur 16 px Überlappung
    this.physics.world.TILE_BIAS = TILE;

    // Aufzug und Erzadern
    this.elevatorPos = this.tileCenter(this.map.elevator);
    this.add.image(this.elevatorPos.x, this.elevatorPos.y, 'elevator').setDepth(2);
    for (const v of this.map.oreVeins) this.addVein(v);
    this.ring = this.add.graphics().setDepth(20);

    // Spieler
    const start = this.tileCenter(this.map.playerStart);
    this.player = this.physics.add.sprite(start.x, start.y, `held-${this.classId}`).setDepth(10);
    this.player.setCircle(13, this.player.width / 2 - 13, this.player.height / 2 - 13).setCollideWorldBounds(true);
    this.syncCompanions();
    this.physics.add.collider(this.player, layer, undefined, wallOnly);

    this.enemies = this.physics.add.group();
    this.bullets = this.physics.add.group();
    this.acid = this.physics.add.group();
    // Splitterflieger fliegen über Wände; Bosse folgen dem Wegfeld und bleiben so von selbst auf Boden
    this.physics.add.collider(this.enemies, layer, undefined, (e) => (e as Enemy).kind !== 'splitterflieger' && !isBossKind((e as Enemy).kind));
    this.physics.add.collider(this.bullets, layer, (b) => (b as Shot).destroy(), wallOnly);
    this.physics.add.collider(this.acid, layer, (b) => (b as Shot).destroy(), wallOnly);
    this.physics.add.overlap(this.bullets, this.enemies, (b, e) => {
      const shot = b as Shot;
      const enemy = e as Enemy;
      if (!shot.active || enemy.hidden || shot.hit?.has(enemy)) return;
      const v = shot.body!.velocity;
      const { x, y } = enemy;
      this.shotHit(enemy, shot.damage, v.x, v.y);
      if (shot.slow > 0 && enemy.active) this.chill(enemy, shot.slow);
      if (shot.pierce > 0) {
        shot.pierce--;
        (shot.hit ??= new Set()).add(enemy);
      } else {
        if (shot.bounces > 0 && !this.ended) this.bounce(shot, enemy, x, y);
        shot.destroy();
      }
    });

    if (stats.bugs > 0) this.pack = new BugPack(this, layer, Math.max(stats.bugs, carry?.bugs ?? 0));
    if (stats.flame) this.flame = new Flamethrower(this);
    if (this.layer === 3) this.glut = new GlutCave(this);
    if (this.layer === 4) this.magnet = new MagnetCave(this);
    if (this.layer === 5) this.urnest = new Urnest(this);
    const robot = host().factory.robot;
    if (robot > 0) this.bot = new MineBot(this, robot);
    if (stats.lightning) this.lightning = new LightningGun(this);

    this.cameras.main.setBounds(0, 0, worldW, worldH).startFollow(this.player, true, 0.15, 0.15);
    this.cameras.main.setBackgroundColor(this.layer === 3 ? 0x24161a : this.layer === 4 ? 0x101a20 : this.layer === 5 ? 0x2a0f26 : 0x2a1838);

    const kb = this.input.keyboard!;
    this.keys = kb.addKeys({ up: 'UP', down: 'DOWN', left: 'LEFT', right: 'RIGHT', w: 'W', a: 'A', s: 'S', d: 'D' }) as typeof this.keys;
    kb.on('keydown-T', (e: KeyboardEvent) => {
      if (!e.repeat || this.classId === 'ingenieur') this.useAbility();
    });
    kb.on('keydown-SPACE', () => this.startDash());
    kb.on('keydown-ESC', () => this.pauseRun());
    const onHidden = () => { if (document.hidden) this.pauseRun(); };
    const onBlur = () => this.pauseRun();
    document.addEventListener('visibilitychange', onHidden);
    window.addEventListener('blur', onBlur);
    this.events.once('shutdown', () => {
      document.removeEventListener('visibilitychange', onHidden);
      window.removeEventListener('blur', onBlur);
    });

    this.look = new RunLook(this, ENEMY_RADIUS);
    this.scene.launch('hud');
    audio.music('einsatz');
  }

  tileCenter(t: TilePos) {
    return { x: t.x * TILE + TILE / 2, y: t.y * TILE + TILE / 2 };
  }

  tileOf(x: number, y: number): TilePos {
    return { x: Math.floor(x / TILE), y: Math.floor(y / TILE) };
  }

  update(_time: number, deltaMs: number) {
    if (this.ended) return;
    if (this.depthDone) {
      // erst die offenen Level-ups, dann die Frage
      if (this.pendingLevels > 0) this.openLevelUp();
      else this.openDescend();
      return;
    }
    const dt = Math.min(deltaMs, 50) / 1000;
    this.state.timeSec += dt;

    this.movePlayer();
    this.updateField();
    this.spawn(deltaMs);
    const swarm = this.spawner.swarmDue(deltaMs, this.depthTime, this.enemies.countActive(true));
    if (swarm > 0) this.warnSwarm(swarm);
    this.updateRage();
    this.updateQueen(deltaMs);
    this.moveEnemies(dt);
    this.glut?.update(dt);
    this.magnet?.update(dt);
    this.urnest?.update(dt);
    if (this.ended) return;
    if (this.state.stats.crowdDamage > 0) this.near = withinRadius(this.player, this.bodies(), BALANCE.crowd.radius).length;
    if (this.flame) this.flame.update(dt);
    else if (this.lightning) this.lightning.update(dt);
    else this.fireRifle(deltaMs);
    if (this.ended) return;
    this.updateShots(dt);
    this.updateGems(dt);
    this.updateLasers(dt);
    this.updateDrones(deltaMs);
    this.updateGrenades(deltaMs);
    this.updateTurrets(dt, deltaMs);
    this.updateEmbers(dt);
    this.updateStomp(dt);
    if (!this.ended) this.pack?.update(dt);
    if (!this.ended) this.bot?.update(dt);
    this.dashKnock();
    this.dash.update(dt * 1000);
    this.contactDamage(dt);
    if (!this.ended) this.regenerate(dt);
    this.updateMiningAndElevator(dt);
    if (this.ended) return;

    this.look.update(dt);
    this.events.emit('hud', this.state);
    if (this.depthDone) return;
    if (this.state.hp <= 0 && !this.revive()) { this.endRun('tod'); return; }
    if (this.pendingLevels > 0) this.openLevelUp();
  }

  /** Einsatz vorbei? (für das Rudel) */
  get over() { return this.ended; }
  /** Wegfeld zum Spieler (für das Rudel). */
  get fieldToPlayer() { return this.field; }

  /** Zweite Chance: einmal je Einsatz mit halbem Leben und 2 Sekunden Schutz weiter. */
  private revive(): boolean {
    if (!this.secondChance) return false;
    this.secondChance = false;
    this.state.hp = Math.ceil(this.state.stats.maxHp / 2);
    this.safeUntil = this.state.timeSec + 2;
    this.events.emit('hint', T.hud.secondChance, '#ffe14d');
    audio.play('levelup');
    this.cameras.main.flash(300, 255, 225, 77);
    this.tweens.add({ targets: this.player, alpha: 0.35, yoyo: true, repeat: 7, duration: 125, onComplete: () => this.player.setAlpha(1) });
    return true;
  }

  /** Sekunden in der aktuellen Höhle (timeSec zählt über alle Tiefen). */
  get depthTime(): number {
    return this.state.timeSec - this.depthStart;
  }

  /** Schadensfaktor der Gegner aus Schicht, Gefahr und Tiefe. */
  get enemyDmg(): number {
    return LAYERS[this.layer].dmgMult * dangerMult(this.danger).dmg * depthMult(this.depth).dmg * awakeMult(this.awake).dmg;
  }

  pauseRun() {
    if (this.ended || !this.scene.isActive()) return;
    this.player.setVelocity(0, 0);
    this.scene.pause();
    this.scene.launch('pause');
  }

  private addVein(v: TilePos) {
    const c = this.tileCenter(v);
    const img = this.add.image(c.x, c.y, 'ore').setDepth(3).setScale(0);
    this.tweens.add({ targets: img, scale: 1.3, duration: 400, ease: 'Back.easeOut', onComplete: () => {
      if (img.active) this.tweens.add({ targets: img, scale: 1.4, yoyo: true, repeat: -1, duration: 900 + this.rng() * 400, ease: 'Sine.easeInOut' });
    } });
    this.veins.push({ tile: v, img });
  }

  /** Neue Erzader auf freiem Boden, nicht zu nah am Spieler, nicht auf Aufzug, Ader oder Geschütz. */
  private respawnVein() {
    const taken = [this.map.elevator, ...(this.map.nests ?? []), ...this.veins.map((v) => v.tile), ...this.turrets.map((t) => t.tile)];
    for (let i = 0; i < 20; i++) {
      const t = pickSpawnTile(this.map, this.rng, this.player, BALANCE.ore.respawnMinDistance);
      if (!t) return;
      if (taken.some((o) => Math.abs(o.x - t.x) <= 1 && Math.abs(o.y - t.y) <= 1)) continue;
      this.addVein(t);
      return;
    }
  }

  private updateMiningAndElevator(dt: number) {
    if (this.oreRespawn.update(dt, this.veins.length)) this.respawnVein();
    const g = this.ring.clear();
    const px = this.player.x, py = this.player.y;
    // Erzader in Reichweite?
    let near: { tile: TilePos; img: Phaser.GameObjects.Image } | null = null;
    let best: number = BALANCE.ore.mineRange;
    for (const v of this.veins) {
      const d = Phaser.Math.Distance.Between(px, py, v.img.x, v.img.y);
      if (d <= best) { best = d; near = v; }
    }
    if (near && (!this.miningVein || this.miningVein.x !== near.tile.x || this.miningVein.y !== near.tile.y)) {
      this.mining.reset();
      this.miningVein = near.tile;
    }
    if (this.mining.update(dt, this.moving, !!near) && near) {
      this.harvest(near);
      this.mining.reset();
      this.miningVein = null;
      if (this.ended) return;
    } else if (near && this.mining.ratio() > 0) {
      audio.play('abbau');
      this.drawRing(g, px, py, this.mining.ratio(), 0x4da6ff);
    }
    if (this.shield > 0) g.lineStyle(3, 0xbfe3ff, 0.8).strokeCircle(px, py, 21);
    if (this.state.stats.turretShield > 0) {
      for (const t of this.turrets) g.lineStyle(2, 0x3ce8d8, 0.35).strokeCircle(t.base.x, t.base.y, BALANCE.turretShieldRange);
    }
    // Aufzug
    const onElevator = Phaser.Math.Distance.Between(px, py, this.elevatorPos.x, this.elevatorPos.y) < 28;
    if (this.extract.update(dt, onElevator)) { audio.play('aufzug'); this.endRun('flucht'); return; }
    if (onElevator) this.drawRing(g, px, py, this.extract.ratio(), 0xffe14d);
  }

  /** Baut eine Erzader fertig ab, für den Spieler oder den Grubenroboter. */
  harvest(vein: { tile: TilePos; img: Phaser.GameObjects.Image }) {
    audio.play('erzFertig');
    const gain = Math.round(BALANCE.ore.orePerVein * this.state.stats.oreYieldMult);
    this.state.ore += gain;
    this.state.glow += LAYERS[this.layer].glowPerVein;
    const glowGain = LAYERS[this.layer].glowPerVein;
    this.events.emit('hint', glowGain > 0 ? T.hud.oreAndGlowGained(gain, glowGain, T.base.items[LAYERS[this.layer].rare!]) : T.hud.oreGained(gain), '#4da6ff');
    if (this.state.stats.oreXp) {
      const lv = this.state.xp.add(BALANCE.ore.xpPerVein);
      if (lv > 0) { this.pendingLevels += lv; this.events.emit('levelup', lv); }
    }
    this.veinsMined++;
    this.shield += this.state.stats.oreShield;
    const img = vein.img;
    this.tweens.killTweensOf(img);
    this.tweens.add({ targets: img, scale: 0, alpha: 0, duration: 250, onComplete: () => img.destroy() });
    this.veins = this.veins.filter((v) => v !== vein);
    if (this.state.stats.veinBlast) {
      const V = BALANCE.veinBlast, G = BALANCE.grenade;
      this.explode(img.x, img.y, grenadeRadius(this.state.stats, G.radius) * V.radius, G.damage * this.state.stats.grenadeDamageMult * V.damage, true);
    }
  }

  private drawRing(g: Phaser.GameObjects.Graphics, x: number, y: number, ratio: number, color: number) {
    g.lineStyle(8, 0x1b1230).beginPath().arc(x, y, 28, 0, Math.PI * 2).strokePath();
    g.lineStyle(5, color).beginPath().arc(x, y, 28, -Math.PI / 2, -Math.PI / 2 + Math.PI * 2 * ratio).strokePath();
  }

  private openLevelUp() {
    audio.play('levelup');
    this.player.setVelocity(0, 0);
    this.scene.pause();
    this.scene.launch('levelup');
  }

  /** Nur für den Rauchtest. */
  grantXp(n: number) {
    this.pendingLevels += this.state.xp.add(n);
  }

  applyChoice(id: UpgradeId) {
    const before = this.state.stats;
    this.state.stats = applyUpgrade(before, id);
    this.state.owned[id] = (this.state.owned[id] ?? 0) + 1;
    // mehr maximale Leben (Panzerplatte, Koloss) heilen den Zuwachs
    this.state.hp += Math.max(0, this.state.stats.maxHp - before.maxHp);
    this.syncCompanions();
    this.pack?.sync();
  }

  /** Kreisel-Laser und Drohnen an die Werte anpassen. */
  syncCompanions() {
    while (this.lasers.length < this.state.stats.orbitLasers) this.lasers.push(this.add.image(this.player.x, this.player.y, 'laser').setDepth(11));
    while (this.drones.length < droneCount(this.state.stats)) {
      this.drones.push({ img: this.add.image(this.player.x, this.player.y, 'drone').setDepth(12), cooldown: 0 });
    }
  }

  /** Was um den Spieler fliegt (für die Schatten). */
  companions() {
    return this.bot ? [...this.drones.map((d) => d.img), this.bot.img] : this.drones.map((d) => d.img);
  }

  private updateLasers(dt: number) {
    if (!this.lasers.length) return;
    const L = BALANCE.orbitLaser;
    this.laserAngle += L.speedRadPerSec * dt;
    const now = this.time.now;
    const enemies = this.activeEnemies();
    this.lasers.forEach((img, i) => {
      const a = this.laserAngle + (i / this.lasers.length) * Math.PI * 2;
      img.setPosition(this.player.x + Math.cos(a) * L.radius, this.player.y + Math.sin(a) * L.radius);
      for (const e of enemies) {
        if (now - e.laserHitAt < L.hitCooldownMs) continue;
        if (Phaser.Math.Distance.Between(img.x, img.y, e.x, e.y) < ENEMY_RADIUS[e.kind] + 10) {
          e.laserHitAt = now;
          this.damageEnemy(e, L.damage * this.state.stats.damageMult);
        }
      }
    });
  }

  private updateDrones(deltaMs: number) {
    const D = BALANCE.drone;
    this.drones.forEach((d, i) => {
      const slot = droneSlot(i, this.drones.length, this.time.now);
      const tx = this.player.x + slot.x, ty = this.player.y + slot.y;
      d.img.x += (tx - d.img.x) * 0.12;
      d.img.y += (ty - d.img.y) * 0.12;
      d.cooldown -= deltaMs;
      if (d.cooldown > 0) return;
      const target = nearest(d.img, this.targets(), D.range);
      if (!target) return;
      d.cooldown = D.intervalMs;
      this.fireBullet(d.img.x, d.img.y, target, D.damage * this.state.stats.damageMult * this.state.stats.droneDamageMult, { pierce: this.state.stats.pierce, bounces: this.state.stats.ricochet });
    });
  }

  private updateGrenades(deltaMs: number) {
    const st = this.state.stats;
    if (!st.grenades) return;
    const G = BALANCE.grenade;
    this.grenadeMs += deltaMs;
    if (this.grenadeMs < G.intervalMs / st.grenadeRateMult) return;
    const target = nearest(this.player, this.activeEnemies(), G.range * st.grenadeRangeMult);
    if (!target) return;
    this.grenadeMs = 0;
    const n = grenadesPerThrow(st);
    const radius = grenadeRadius(st, G.radius);
    for (let i = 0; i < n; i++) {
      this.grenadesThrown++;
      // erste Granate aufs Ziel, weitere verstreut um den Zielpunkt
      const a = this.rng() * Math.PI * 2, d = i === 0 ? 0 : 40 + this.rng() * 60;
      const tx = target.x + Math.cos(a) * d, ty = target.y + Math.sin(a) * d;
      const g = this.add.image(this.player.x, this.player.y, 'grenade').setDepth(13);
      this.tweens.add({ targets: g, x: tx, y: ty, angle: 540, duration: G.flightMs, ease: 'Quad.easeOut' });
      this.tweens.add({ targets: g, scale: 1.6, yoyo: true, duration: G.flightMs / 2, ease: 'Sine.easeOut',
        onComplete: () => { g.destroy(); this.explode(tx, ty, radius, G.damage * st.grenadeDamageMult, true); } });
    }
  }

  /** mining = Granate oder Aderbombe: dafür gelten Glutboden und Druckwelle. */
  explode(x: number, y: number, radius: number, damage: number, mining = false) {
    if (this.ended) return;
    const full = radius / 64;
    const ring = this.add.image(x, y, 'knall').setDepth(12).setScale(full * 0.35).setRotation(x);
    this.tweens.add({ targets: ring, scale: full * 1.08, alpha: 0, duration: 300, ease: 'Quad.easeOut', onComplete: () => ring.destroy() });
    for (let i = 0; i < 4; i++) {
      const a = (i / 4) * Math.PI * 2 + x, s = this.add.image(x, y, 'staub').setTint(0x5a4a5c).setDepth(11.9).setScale(0.5).setAlpha(0.6);
      this.tweens.add({ targets: s, x: x + Math.cos(a) * radius * 0.6, y: y + Math.sin(a) * radius * 0.6 - 14, scale: radius / 34, alpha: 0, duration: 620, ease: 'Quad.easeOut', onComplete: () => s.destroy() });
    }
    const burst = this.add.particles(x, y, 'spark', { speed: { min: 100, max: 260 }, lifespan: 350, scale: { start: 1.2, end: 0 }, emitting: false, tint: [0xffe14d, 0xff8a3d] });
    burst.explode(16);
    this.time.delayedCall(450, () => burst.destroy());
    this.cameras.main.shake(90, 0.003);
    const st = this.state.stats;
    for (const { e } of withinRadius({ x, y }, this.bodies(), radius)) {
      this.damageEnemy(e, damage);
      if (this.ended) return;
      if (!mining || st.blastStun <= 0 || !e.active || isBossKind(e.kind)) continue;
      e.stunUntil = this.state.timeSec + st.blastStun;
      this.push(e, x, y);
    }
    if (mining && st.emberDps > 0) {
      const img = this.add.image(x, y, 'glutfleck').setDisplaySize(radius * 2, radius * 2).setRotation(y).setDepth(1);
      this.embers.push({ x, y, radius, until: this.state.timeSec + BALANCE.ember.sec, img });
    }
  }

  /** Gegner mit Körperradius, für Flächentreffer. */
  private bodies() {
    return this.activeEnemies().map((e) => ({ x: e.x, y: e.y, r: ENEMY_RADIUS[e.kind], e }));
  }

  /** Stößt einen Gegner von einem Punkt weg, nur so weit, wie Boden ist (nie in eine Wand). */
  push(e: Enemy, fromX: number, fromY: number) {
    if (e.kind === 'brutnest') return; // festgewachsen
    const a = Phaser.Math.Angle.Between(fromX, fromY, e.x, e.y);
    for (const d of [36, 24, 12]) {
      const nx = e.x + Math.cos(a) * d, ny = e.y + Math.sin(a) * d;
      if (isFloor(this.map, Math.floor(nx / TILE), Math.floor(ny / TILE))) { e.setPosition(nx, ny); return; }
    }
  }

  private chill(e: Enemy, slow: number) {
    e.slow = isBossKind(e.kind) ? slow * BALANCE.slow.bossFactor : slow;
    e.slowUntil = this.state.timeSec + BALANCE.slow.sec;
  }

  /** Grundfarbe nach einem Treffer: gebremste Gegner bleiben bläulich. */
  private baseTint(e: Enemy) {
    if (e.slowUntil > this.state.timeSec) e.setTint(0x9fdcff);
    else e.clearTint();
  }

  /** Querschläger: neue Kugel vom getroffenen Gegner zum nächsten sichtbaren. */
  private bounce(shot: Shot, enemy: Enemy, x: number, y: number) {
    const hit = new Set(shot.hit).add(enemy);
    const R = BALANCE.ricochet;
    const list = withinRadius({ x, y }, this.bodies(), R.range).map((b) => b.e).filter((e) => !hit.has(e) && shotClear(this.map, { x, y }, e, 4));
    const next = nearest({ x, y }, list, Infinity);
    if (next) this.fireBullet(x, y, next, shot.damage * R.damage, { bounces: shot.bounces - 1, hit });
  }

  /** Glut brennt alle 0,5 s; mehrere Flächen übereinander zählen nur einmal. */
  private updateEmbers(dt: number) {
    if (!this.embers.length) return;
    const E = BALANCE.ember, now = this.state.timeSec;
    // viele Flächen übereinander blasser zeichnen, damit man Gegner und Boden noch sieht
    const thin = Math.min(1, 3 / this.embers.length);
    this.embers = this.embers.filter((m) => {
      if (m.until > now) { m.img.setAlpha(thin * (0.35 + 0.65 * ((m.until - now) / E.sec))); return true; }
      m.img.destroy();
      return false;
    });
    this.emberMs += dt * 1000;
    if (this.emberMs < E.tickMs) return;
    this.emberMs -= E.tickMs;
    const dmg = (this.state.stats.emberDps * E.tickMs) / 1000;
    for (const b of this.bodies()) {
      if (b.e.kind === 'splitterflieger') continue; // fliegt drüber
      if (!this.embers.some((m) => Math.hypot(m.x - b.x, m.y - b.y) <= m.radius + b.r)) continue;
      this.damageEnemy(b.e, dmg);
      if (this.ended) return;
    }
  }

  /** Stampfer (Tank): wartet geladen, bis ein Gegner nah genug ist. */
  private updateStomp(dt: number) {
    const st = this.state.stats, S = BALANCE.stomp;
    if (st.stomp <= 0 || this.ended) return;
    this.stompMs += dt * 1000;
    if (this.stompMs < S.intervalMs) return;
    const hits = withinRadius(this.player, this.bodies(), S.radius);
    if (!hits.length) return;
    this.stompMs = 0;
    const ring = this.add.circle(this.player.x, this.player.y, S.radius).setStrokeStyle(6, 0xffe14d, 0.9).setDepth(4).setScale(0.2);
    this.tweens.add({ targets: ring, scale: 1, alpha: 0, duration: 300, ease: 'Quad.easeOut', onComplete: () => ring.destroy() });
    const dmg = st.stomp * weaponDamageMult(st);
    for (const { e } of hits) {
      this.damageEnemy(e, dmg);
      if (this.ended) return;
    }
  }

  turretCount(): number {
    return this.turrets.length;
  }

  turretsLeft(): number {
    return Math.max(0, this.state.stats.turretMax - this.turrets.length);
  }

  private placeTurret() {
    if (this.ended || !this.scene.isActive()) return;
    const tile = this.tileOf(this.player.x, this.player.y);
    const plan = planTurret(this.map, tile, this.turrets.map((t) => t.tile), this.state.stats.turretMax);
    if (plan.action === 'ablehnen') {
      const msg = plan.reason === 'wand' ? T.hud.turretWall : plan.reason === 'keine' ? T.hud.turretNone : T.hud.turretTaken;
      this.events.emit('hint', msg, '#ffb020');
      return;
    }
    if (plan.action === 'ersetzen') {
      const old = this.turrets.splice(plan.index, 1)[0];
      this.removeTurret(old, false);
      this.events.emit('hint', T.hud.turretMoved, '#ffb020');
    }
    const c = this.tileCenter(tile);
    const base = this.add.image(c.x, c.y, 'turret').setDepth(6);
    const gun = this.add.image(c.x, c.y, 'turretGun').setOrigin(0.15, 0.5).setDepth(7);
    base.setScale(0.2);
    this.tweens.add({ targets: base, scale: 1, duration: 200, ease: 'Back.easeOut' });
    const thp = BALANCE.turret.hp * this.state.stats.turretHpMult;
    this.turrets.push({ tile, base, gun, hp: thp, maxHp: thp, cooldown: 0, since: this.state.timeSec });
  }

  private removeTurret(t: Turret, destroyed: boolean) {
    const burst = this.add.particles(t.base.x, t.base.y, 'spark', {
      speed: { min: 80, max: destroyed ? 220 : 120 }, lifespan: 400, scale: { start: 1, end: 0 }, emitting: false, tint: 0xffb020,
    });
    burst.explode(destroyed ? 14 : 6);
    this.time.delayedCall(500, () => burst.destroy());
    const { x, y } = t.base;
    t.base.destroy();
    t.gun.destroy();
    const B = BALANCE.turretBlast, blast = this.state.stats.turretBlast;
    if (blast > 0 && (destroyed || this.state.timeSec - t.since >= B.minStandSec)) this.explode(x, y, B.radius, blast);
  }

  private updateTurrets(dt: number, deltaMs: number) {
    const TU = BALANCE.turret;
    const enemies = this.targets();
    this.turrets = this.turrets.filter((t) => {
      t.cooldown -= deltaMs;
      const target = nearest(t.base, enemies, TU.range);
      if (target) {
        t.gun.setRotation(Phaser.Math.Angle.Between(t.base.x, t.base.y, target.x, target.y));
        if (t.cooldown <= 0) {
          t.cooldown = TU.intervalMs / this.state.stats.turretFireRateMult;
          const st = this.state.stats;
          const second = st.turretTwin ? nearest(t.base, enemies.filter((e) => e !== target && e.active), TU.range) : null;
          for (const e of second ? [target, second] : [target]) {
            this.fireBullet(t.base.x, t.base.y, e, TU.damage * st.turretDamageMult, { slow: st.turretSlow });
          }
        }
      }
      for (const e of enemies) {
        if (e.active && e.stunUntil <= this.state.timeSec && Phaser.Math.Distance.Between(e.x, e.y, t.base.x, t.base.y) < ENEMY_RADIUS[e.kind] + 15) t.hp -= e.contactDps * dt;
      }
      if (t.hp > 0) t.hp = Math.min(t.maxHp, t.hp + this.state.stats.turretRegen * dt);
      t.base.setAlpha(0.5 + 0.5 * Math.max(0, t.hp / t.maxHp));
      if (t.hp > 0) return true;
      this.removeTurret(t, true);
      return false;
    });
  }

  private movePlayer() {
    const { x: vx, y: vy } = this.wish();
    this.moving = vx !== 0 || vy !== 0;
    this.dash.remember(vx, vy);
    if (this.dash.active) {
      const v = (BALANCE.dash.distance / BALANCE.dash.durationMs) * 1000;
      this.player.setVelocity(this.dash.dir.x * v, this.dash.dir.y * v);
      return;
    }
    this.player.setVelocity(vx * this.state.stats.speed, vy * this.state.stats.speed);
    if (vx) this.player.setFlipX(vx < 0);
  }

  private updateField() {
    // steht der Spieler in Lava, laufen alle zum nächsten Ufer
    let t = this.tileOf(this.player.x, this.player.y);
    if (this.map.tiles[t.y]?.[t.x] === 'lava') {
      const f = nearestFloor(this.map, this.player.x, this.player.y);
      t = this.tileOf(f.x, f.y);
    }
    if (t.x !== this.fieldTile.x || t.y !== this.fieldTile.y) {
      this.fieldTile = t;
      this.field = distanceField(this.map, t);
    }
  }

  private spawn(deltaMs: number) {
    const kinds = this.spawner.update(deltaMs, this.depthTime, this.enemies.countActive(true) - this.bosses.length);
    for (const kind of kinds) {
      const tile = pickSpawnTile(this.map, this.rng, this.player, BALANCE.spawner.minSpawnDistance);
      // ein Boss darf nie ausfallen, sonst endet die Höhle nicht
      if (tile) this.spawnEnemy(kind, tile);
      else if (isBossKind(kind)) this.spawnEnemy(kind, this.map.elevator);
    }
  }

  spawnEnemy(kind: EnemyKind, tile: TilePos): Enemy {
    const p = this.tileCenter(tile);
    return this.spawnEnemyAt(kind, p.x, p.y);
  }

  spawnEnemyAt(kind: EnemyKind, x: number, y: number): Enemy {
    const p = { x, y };
    const e = new Enemy(this, p.x, p.y, kind);
    this.add.existing(e);
    this.enemies.add(e);
    const r = ENEMY_RADIUS[kind];
    e.setCircle(r, e.width / 2 - r, e.height / 2 - r);
    e.kind = kind;
    const es = enemyStats(kind, this.layer, this.danger, this.depth, this.awake);
    e.maxHp = e.hp = es.hp;
    e.speed = es.speed;
    e.contactDps = es.contactDps;
    e.xpValue = es.xp;
    e.shotMs = 0;
    e.steer = null;
    e.steerAt = 0;
    e.strafeDir = this.rng() < 0.5 ? 1 : -1;
    e.strafeAt = 0;
    const isBoss = isBossKind(kind);
    e.setDepth(isBoss ? 9 : 5);
    if (isBoss) {
      this.bosses.push(e);
      e.bornAt = this.state.timeSec;
      e.setPushable(false);
      e.setCircle(30, e.width / 2 - 30, e.height / 2 - 30);
      this.events.emit('hint', this.bosses.length > 1 ? T.hud.bothArrive(T.hud.bosses[this.bosses[0].kind as keyof typeof T.hud.bosses], T.hud.bosses[kind]) : T.hud.arrives[kind], '#ff4d6d');
      audio.play('bossWarnung');
      audio.music('boss');
      this.cameras.main.shake(400, 0.006);
    }
    e.setScale(0.2);
    this.tweens.add({ targets: e, scale: 1, duration: 250, ease: 'Back.easeOut' });
    if (kind === 'glutwurm') this.glut?.addWorm(e);
    if (kind === 'eisenkoloss') this.magnet?.addKoloss(e);
    if (kind === 'urmutter') this.urnest?.addMutter(e);
    return e;
  }

  /** In den Tiefen werden Bosse mit der Zeit wütender, damit niemand ewig stehen bleibt. */
  private updateRage() {
    for (const b of this.bosses) {
      const level = rageLevel(this.state.timeSec - b.bornAt, this.depth);
      if (level === b.rage) continue;
      b.rage = level;
      const m = rageMult(level), es = enemyStats(b.kind, this.layer, this.danger, this.depth, this.awake);
      b.rageDmg = m.dmg;
      b.contactDps = es.contactDps * m.dmg;
      b.speed = es.speed * m.speed;
      if (level === 1) this.events.emit('hint', T.hud.rages[b.kind as BossKind], '#ff4d6d');
      audio.play('bossWarnung');
      // der Wurm wächst beim Auftauchen selbst, zwei Tweens würden sich stören
      if (b.kind !== 'glutwurm') this.tweens.add({ targets: b, scale: 1.25, yoyo: true, duration: 180 });
    }
  }

  private moveEnemies(dt: number) {
    const px = this.player.x, py = this.player.y;
    const now = this.time.now;
    const SP = BALANCE.spucker;
    for (const obj of this.enemies.getChildren()) {
      const e = obj as Enemy;
      if (!e.active) continue;
      const t = this.state.timeSec;
      if (this.glut?.moves(e, dt) || this.magnet?.moves(e, dt) || this.urnest?.moves(e)) continue;
      if (e.stunUntil > t) { e.setVelocity(0, 0); continue; }
      if (e.slow > 0 && e.slowUntil <= t) { e.slow = 0; e.clearTint(); }
      const pace = (1 - e.slow) * (this.flame?.pace(e) ?? 1);
      const dist = Phaser.Math.Distance.Between(e.x, e.y, px, py);
      const body = isBossKind(e.kind) ? BOSS_PATH_RADIUS : ENEMY_RADIUS[e.kind];

      if (e.kind === 'splitterflieger') {
        // fliegt geradewegs auf den Spieler zu, über Wände hinweg
        const a = Phaser.Math.Angle.Between(e.x, e.y, px, py);
        e.setVelocity(Math.cos(a) * e.speed * pace, Math.sin(a) * e.speed * pace);
        e.setRotation(a);
        continue;
      }
      // Lenkziel: direkt zum Spieler, wenn frei und nah; sonst den Weg entlang (alle ~150 ms neu)
      // Bosse jedes Bild neu: ohne Wand-Kollision dürfen sie nicht über das Ziel hinausschießen
      if (now >= e.steerAt || isBossKind(e.kind)) {
        e.steerAt = now + 120 + this.rng() * 60;
        if (dist < TILE * 4 && segmentClear(this.map, e, this.player, body)) e.steer = null;
        else e.steer = steerTarget(this.map, this.field, e, body);
      }
      let tx = e.steer?.x ?? px, ty = e.steer?.y ?? py;
      let speed: number = e.speed;

      if (e.kind === 'spucker' || e.kind === 'amme') {
        const keep = e.kind === 'amme' ? BALANCE.amme.keepDistance : SP.keepDistance;
        // Spucker schießen und dabei in Bewegung bleiben: Abstand halten, seitlich kreisen, bei Nähe zurückweichen
        const inBand = dist < keep + 60;
        if (inBand && shotClear(this.map, e, this.player, 6)) {
          const away = Phaser.Math.Angle.Between(px, py, e.x, e.y);
          const blocked = !e.body!.blocked.none;
          if (blocked || now >= e.strafeAt) { e.strafeDir *= -1; e.strafeAt = now + 1500 + this.rng() * 2000; }
          const a = dist < keep - 40 ? away : away + (Math.PI / 2) * e.strafeDir;
          tx = e.x + Math.cos(a) * 40;
          ty = e.y + Math.sin(a) * 40;
          speed = e.speed * 0.85;
        }
        e.shotMs += dt * 1000;
        if (e.kind === 'spucker' && dist < keep + 120 && e.shotMs >= SP.shotIntervalMs) {
          e.shotMs = 0;
          this.fireAcid(e.x, e.y, Phaser.Math.Angle.Between(e.x, e.y, px, py), SP.shotSpeed, SP.shotDamage * this.enemyDmg, e);
        }
      }
      if (e.kind === 'boss') {
        e.shotMs += dt * 1000;
        if (e.shotMs >= BALANCE.boss.burstIntervalMs) {
          e.shotMs = 0;
          const n = BALANCE.boss.burstCount;
          const off = this.rng() * Math.PI;
          for (let i = 0; i < n; i++) this.fireAcid(e.x, e.y, off + (i / n) * Math.PI * 2, BALANCE.boss.shotSpeed, BALANCE.boss.shotDamage * this.enemyDmg * e.rageDmg, e);
          this.tweens.add({ targets: e, scale: 1.12, yoyo: true, duration: 120 });
        }
      }
      // zahme Käfer halten Läufer auf
      const decoy = this.pack && LURED.includes(e.kind) ? this.pack.decoy(e) : null;
      if (decoy) { tx = decoy.x; ty = decoy.y; if (Math.hypot(tx - e.x, ty - e.y) < 14) speed = 0; }
      const a = Phaser.Math.Angle.Between(e.x, e.y, tx, ty);
      // Königin bleibt beim Zielen stehen
      if (e.kind === 'koenigin' && this.aimLine) speed = 0;
      e.setVelocity(Math.cos(a) * speed * pace, Math.sin(a) * speed * pace);
      if (TURNS.includes(e.kind)) {
        e.facing = a;
        e.setRotation(a);
      } else e.setFlipX(px < e.x);
    }
  }

  /** Zähler der gezeigten Schwarm-Warnungen (Rauchtest). */
  warnings = 0;
  /** Zähler der erzeugten Schwarm-Flieger (Rauchtest). */
  swarmFliers = 0;
  private wallLayer!: Phaser.Tilemaps.TilemapLayer;
  /** Königin: aktive Säulen, Zähler für den Rauchtest, Zeitgeber. */
  pillars: { tile: TilePos; img: Phaser.GameObjects.Image }[] = [];
  pillarsGone = 0;
  beams = 0;
  private pillarMs = 0;
  private beamMs = 0;
  private aimLine: Phaser.GameObjects.Graphics | null = null;

  /** Königin: Säulen um den Spieler und Strahl mit Ziellinie. */
  private updateQueen(deltaMs: number) {
    const q = this.bosses.find((b) => b.active && b.kind === 'koenigin');
    if (!q) return;
    const K = BALANCE.koenigin;
    this.pillarMs += deltaMs;
    if (this.pillarMs >= K.pillarIntervalMs) {
      this.pillarMs = 0;
      this.warnPillars(K.pillarMin + Math.floor(this.rng() * (K.pillarMax - K.pillarMin + 1)));
    }
    if (this.aimLine) return;
    this.beamMs += deltaMs;
    if (this.beamMs < K.beamIntervalMs) return;
    this.beamMs = 0;
    // Richtung beim Zielen festlegen: Seitschritt oder Dash weicht aus
    const angle = Phaser.Math.Angle.Between(q.x, q.y, this.player.x, this.player.y);
    const line = this.add.graphics().setDepth(12);
    this.aimLine = line;
    const draw = () => {
      if (!q.active) return;
      const end = beamEnd(this.map, q, angle, K.beamLen);
      line.clear().lineStyle(3, 0xff4d6d, 0.9).lineBetween(q.x, q.y, end.x, end.y);
    };
    draw();
    const aim = this.time.addEvent({ delay: 50, loop: true, callback: draw });
    this.time.delayedCall(K.beamAimMs, () => {
      aim.remove();
      line.destroy();
      this.aimLine = null;
      if (!q.active || this.ended) return;
      this.fireBeam(q, angle);
    });
  }

  private fireBeam(from: Enemy, angle: number) {
    const K = BALANCE.koenigin;
    const end = beamEnd(this.map, from, angle, K.beamLen);
    const g = this.add.graphics().setDepth(12);
    g.lineStyle(K.beamHalfWidth * 2, 0x7ff0ff, 0.85).lineBetween(from.x, from.y, end.x, end.y);
    g.lineStyle(K.beamHalfWidth, COLORS.white, 0.9).lineBetween(from.x, from.y, end.x, end.y);
    this.tweens.add({ targets: g, alpha: 0, duration: 200, onComplete: () => g.destroy() });
    this.beams++;
    // Körper des Spielers (13 px) zählt mit
    if (beamHits(this.map, from, angle, this.player, K.beamHalfWidth + 13, K.beamLen)) {
      this.hurtPlayer(K.beamDamage * this.enemyDmg * from.rageDmg);
    }
  }

  /** 1 s Risse auf dem Boden, dann wachsen die Säulen (wenn sie dann noch niemanden einsperren). */
  private warnPillars(count: number) {
    const player = this.playerTile();
    const avoid = this.pillarAvoid();
    const spawnCheck = [this.map.elevator];
    const tiles = pickPillarTiles(this.map, this.rng, player, avoid, count, spawnCheck);
    const cracks = tiles.map((t) => {
      const c = this.tileCenter(t);
      const img = this.add.image(c.x, c.y, 'riss').setDepth(3).setAlpha(0.4);
      this.tweens.add({ targets: img, alpha: 1, duration: 250, yoyo: true, repeat: 1 });
      return img;
    });
    this.time.delayedCall(BALANCE.koenigin.pillarWarnMs, () => {
      cracks.forEach((c) => c.destroy());
      if (this.ended) return;
      let grown = false;
      for (const t of tiles) {
        // Sperrfelder neu: inzwischen gestellte Geschütze oder nachgewachsene Adern
        if (!canGrowPillar(this.map, t, this.playerTile(), spawnCheck, this.pillarAvoid())) continue;
        this.growPillar(t);
        grown = true;
      }
      if (grown) this.fieldTile = { x: -1, y: -1 }; // Wegfindung neu berechnen
    });
  }

  private growPillar(t: TilePos) {
    this.map.tiles[t.y][t.x] = 'wall';
    this.wallLayer.putTileAt(2, t.x, t.y);
    const c = this.tileCenter(t);
    const img = this.add.image(c.x, c.y + 4, 'saeule').setDepth(6).setScale(0.3, 0.1);
    this.tweens.add({ targets: img, scaleX: 1, scaleY: 1, duration: 180, ease: 'Back.easeOut' });
    // Gegner auf dem Feld zur Seite schieben
    for (const e of this.activeEnemies()) {
      if (e.kind === 'splitterflieger' || Math.floor(e.x / TILE) !== t.x || Math.floor(e.y / TILE) !== t.y) continue;
      const p = nearestFloor(this.map, e.x, e.y);
      e.setPosition(p.x, p.y);
      e.body!.reset(p.x, p.y);
    }
    const pillar = { tile: t, img };
    this.pillars.push(pillar);
    this.time.delayedCall(BALANCE.koenigin.pillarLifeMs, () => {
      if (!this.pillars.includes(pillar)) return;
      this.pillars = this.pillars.filter((p) => p !== pillar);
      this.map.tiles[t.y][t.x] = 'floor';
      this.wallLayer.putTileAt(0, t.x, t.y);
      this.tweens.add({ targets: img, alpha: 0, scaleY: 0.2, duration: 200, onComplete: () => img.destroy() });
      this.pillarsGone++;
      this.fieldTile = { x: -1, y: -1 };
    });
  }

  /** Felder, auf denen keine Säule wachsen darf: Aufzug (3×3), Erzadern, Geschütze, bestehende Säulen. */
  pillarAvoid(): TilePos[] {
    const turretTiles = this.turrets.map((t) => ({ x: Math.floor(t.base.x / TILE), y: Math.floor(t.base.y / TILE) }));
    return [...this.elevatorArea(), ...this.veins.map((v) => v.tile), ...(this.map.nests ?? []), ...turretTiles, ...this.pillars.map((p) => p.tile)];
  }

  private playerTile(): TilePos {
    return { x: Math.floor(this.player.x / TILE), y: Math.floor(this.player.y / TILE) };
  }

  private elevatorArea(): TilePos[] {
    const out: TilePos[] = [];
    for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) out.push({ x: this.map.elevator.x + dx, y: this.map.elevator.y + dy });
    return out;
  }

  /** Schwarm ankündigen: 1 s Warnzeichen am Bildrand, dann kommen die Flieger von dort. */
  warnSwarm(n: number) {
    const a = this.rng() * Math.PI * 2;
    const cam = this.cameras.main;
    const w = cam.width, h = cam.height;
    // Punkt am Bildrand in Richtung a
    const k = Math.min((w / 2 - 40) / Math.abs(Math.cos(a) || 1e-6), (h / 2 - 40) / Math.abs(Math.sin(a) || 1e-6));
    const sign = this.add.image(w / 2 + Math.cos(a) * k, h / 2 + Math.sin(a) * k, 'warnung').setScrollFactor(0).setDepth(30);
    this.tweens.add({ targets: sign, alpha: 0.2, yoyo: true, repeat: -1, duration: 120 });
    this.warnings++;
    audio.play('schwarm');
    this.time.delayedCall(BALANCE.splitterflieger.warnMs, () => {
      sign.destroy();
      if (this.ended) return;
      const room = LAYERS[this.layer].maxAlive - this.enemies.countActive(true);
      const v = cam.worldView;
      const d = Math.hypot(v.width, v.height) / 2 + 40;
      const worldW = this.map.width * TILE, worldH = this.map.height * TILE;
      for (let i = 0; i < Math.min(n, room); i++) {
        const x = Phaser.Math.Clamp(v.centerX + Math.cos(a) * d + (this.rng() - 0.5) * 90, 8, worldW - 8);
        const y = Phaser.Math.Clamp(v.centerY + Math.sin(a) * d + (this.rng() - 0.5) * 90, 8, worldH - 8);
        this.spawnEnemyAt('splitterflieger', x, y);
        this.swarmFliers++;
      }
    });
  }

  fireAcid(x: number, y: number, angle: number, speed: number, damage: number, from?: Enemy) {
    const s = this.physics.add.image(x, y, 'acid') as Shot;
    this.acid.add(s);
    s.setCircle(5, s.width / 2 - 5, s.height / 2 - 5).setDepth(8).setRotation(angle);
    s.damage = damage;
    s.age = 0;
    s.life = 4000;
    s.from = from;
    s.sid = ++shotSeq;
    s.setVelocity(Math.cos(angle) * speed, Math.sin(angle) * speed);
  }

  fireBullet(x: number, y: number, target: { x: number; y: number }, damage: number, o: { texture?: string; angleOffset?: number; pierce?: number; bounces?: number; slow?: number; hit?: Set<Enemy> } = {}) {
    const a = Phaser.Math.Angle.Between(x, y, target.x, target.y) + (o.angleOffset ?? 0);
    const s = this.physics.add.image(x, y, o.texture ?? 'bullet') as Shot;
    this.bullets.add(s);
    s.setCircle(4, s.width / 2 - 4, s.height / 2 - 4).setDepth(8).setRotation(a);
    s.damage = damage;
    s.age = 0;
    s.life = (BALANCE.rifle.range / BALANCE.rifle.projectileSpeed) * 1000 + 150;
    s.sid = ++shotSeq;
    s.pierce = o.pierce ?? 0;
    s.bounces = o.bounces ?? 0;
    s.slow = o.slow ?? 0;
    if (o.hit) s.hit = o.hit;
    if (s.slow > 0) s.setTint(0x7ff0ff);
    s.setVelocity(Math.cos(a) * BALANCE.rifle.projectileSpeed, Math.sin(a) * BALANCE.rifle.projectileSpeed);
  }

  /** Nur für den Rauchtest. */
  veinTiles(): TilePos[] {
    return this.veins.map((v) => v.tile);
  }

  /** Nur für den Rauchtest. */
  gemPositions() {
    return this.gems.map((g) => ({ x: g.x, y: g.y }));
  }

  activeEnemies(): Enemy[] {
    return (this.enemies.getChildren() as Enemy[]).filter((e) => e.active && !e.hidden);
  }

  /** Gegner, auf die sich Schießen lohnt: Nester stehen still und zählen nur, wenn der Spieler sie sehen kann. */
  targets(): Enemy[] {
    const all = this.activeEnemies();
    return this.urnest ? all.filter((e) => e.kind !== 'brutnest' || shotClear(this.map, this.player, e, 4)) : all;
  }

  /** Faktor auf die Wellen (Nester im Urnest). */
  setWaves(f: number) {
    this.spawner.waves = f;
  }

  private fireRifle(deltaMs: number) {
    this.fireMs += deltaMs;
    const adren = this.state.timeSec < this.adrenalineUntil ? 1 + this.state.stats.adrenaline : 1;
    const interval = BALANCE.rifle.intervalMs / (this.state.stats.fireRateMult * adren * (this.state.timeSec < this.rushUntil ? 1 + this.state.stats.killRush : 1));
    if (this.fireMs < interval) return;
    const target = this.urnest?.aim(BALANCE.rifle.range) ?? nearest(this.player, this.targets(), BALANCE.rifle.range);
    if (!target) { this.fireMs = interval; return; }
    this.fireMs = 0;
    audio.play('schuss');
    this.look.shot(Phaser.Math.Angle.Between(this.player.x, this.player.y, target.x, target.y));
    const st = this.state.stats;
    const dmg = this.rifleDamage();
    const n = shotsPerVolley(st);
    // Fächer: erste Kugel genau aufs Ziel mit vollem Schaden, jede weitere 70 %; höchstens ~70° breit
    const step = n > 1 ? Math.min(BALANCE.rifle.spreadRad, 0.6 / Math.ceil((n - 1) / 2)) : 0;
    volleyOffsets(n, step).forEach((off, i) => {
      this.fireBullet(this.player.x, this.player.y, target, i === 0 ? dmg : dmg * BALANCE.rifle.extraShotDamage, { angleOffset: off, pierce: st.pierce, bounces: st.ricochet });
    });
  }

  rifleDamage(): number {
    return BALANCE.rifle.damage * weaponDamageMult(this.state.stats) * this.gearDamage;
  }

  /** Kugelsturm (Soldat): Kugeln rundum. */
  private fireRing() {
    const st = this.state.stats, n = BALANCE.dashVolley.shots, { x, y } = this.player;
    for (let i = 0; i < n; i++) {
      this.fireBullet(x, y, { x: x + 1, y }, this.rifleDamage(), { angleOffset: (i / n) * Math.PI * 2, pierce: st.pierce, bounces: st.ricochet });
    }
  }

  private updateShots(dt: number) {
    for (const g of [this.bullets, this.acid]) {
      for (const obj of [...g.getChildren()]) {
        const s = obj as Shot;
        if (!s.active) continue;
        s.age += dt * 1000;
        if (s.age > s.life) s.destroy();
        else if (g === this.bullets && this.magnet) {
          this.magnet.bend(s);
          s.setRotation(Math.atan2(s.body!.velocity.y, s.body!.velocity.x));
        }
      }
    }
  }

  /** Treffer durch ein Geschoss (Gewehr, Drohne, Geschütz): der Panzer der Käfer halbiert Schüsse von vorne. Gibt den Schaden zurück. */
  shotHit(e: Enemy, damage: number, vx: number, vy: number): number {
    const f = e.kind === 'panzerkaefer' ? frontArmorFactor(e.facing, Math.atan2(vy, vx)) : 1;
    const crit = this.state.stats.critChance > 0 && this.rng() < this.state.stats.critChance;
    const dealt = damage * f * (crit ? BALANCE.crit.mult : 1);
    if (crit) {
      const mark = this.add.image(e.x, e.y, 'spark').setTint(0xffe14d).setDepth(9).setScale(1.5);
      this.tweens.add({ targets: mark, scale: 4, alpha: 0, duration: 180, onComplete: () => mark.destroy() });
    }
    this.damageEnemy(e, dealt, f < 1);
    return dealt;
  }

  damageEnemy(e: Enemy, amount: number, armored = false) {
    if (!e.active || e.hidden) return;
    const st = this.state.stats;
    const big = isBossKind(e.kind) || e.kind === 'panzerkaefer' ? 1 + st.bigGame : 1;
    const acid = e.acidUntil > this.state.timeSec ? 1 + e.acidTaken : 1;
    const dazed = e.kind === 'glutwurm' && e.stunUntil > this.state.timeSec ? BALANCE.glutwurm.dazeDamage : 1;
    const taken = (this.magnet?.taken(e) ?? 1) * (this.urnest?.taken(e) ?? 1);
    if (taken < 1) armored = true;
    e.hp -= amount * dazed * taken * this.starPower * big * acid * situationMult(st, this.veinsMined, this.near);
    if (armored) {
      const spark = this.add.image(e.x + Math.cos(e.facing) * 14, e.y + Math.sin(e.facing) * 14, 'spark').setTint(0xc8cdd8).setDepth(9);
      this.tweens.add({ targets: spark, scale: 1.8, alpha: 0, duration: 160, onComplete: () => spark.destroy() });
    }
    e.setTint(armored ? 0xc8cdd8 : 0xff7777);
    this.time.delayedCall(60, () => e.active && this.baseTint(e));
    this.urnest?.afterHit(e);
    if (e.hp <= 0) this.killEnemy(e);
    else audio.play('treffer');
  }

  protected killEnemy(e: Enemy) {
    this.state.kills++;
    this.rushUntil = this.state.timeSec + BALANCE.killRushSec;
    const heal = this.state.stats.killHeal;
    if (heal > 0 && this.state.hp > 0) this.state.hp = Math.min(this.state.stats.maxHp, this.state.hp + heal);
    audio.play('platzt');
    const burst = this.add.particles(e.x, e.y, 'spark', {
      speed: { min: 60, max: 180 }, lifespan: 300, scale: { start: 0.8, end: 0 }, quantity: 8, emitting: false,
      tint: KILL_TINT[e.kind],
    });
    burst.explode(8);
    this.time.delayedCall(400, () => burst.destroy());
    if (e.kind === 'brutnest') this.urnest?.onKill(e);
    else if (!isBossKind(e.kind)) {
      // Flieger sterben auch über Wänden: Kristall auf den nächsten Boden legen
      const onFloor = isFloor(this.map, Math.floor(e.x / TILE), Math.floor(e.y / TILE));
      const at = onFloor ? { x: e.x, y: e.y } : nearestFloor(this.map, e.x, e.y);
      const gem = this.add.image(at.x, at.y, 'gem').setDepth(4);
      gem.setData('xp', e.xpValue);
      if (e.kind === 'spucker') gem.setScale(1.4);
      this.gems.push(gem);
      this.pack?.onKill(e.x, e.y);
      this.flame?.onKill(e);
      this.glut?.onKill(e);
      this.magnet?.onKill(e);
      this.urnest?.onKill(e);
    }
    if (this.bosses.includes(e)) {
      this.bosses = this.bosses.filter((b) => b !== e);
      const kind = e.kind as BossKind;
      e.destroy();
      this.cameras.main.shake(500, 0.01);
      host().beatBoss(BOSS_LAYER[kind]);
      if (this.bosses.length === 0) this.finishDepth();
      return;
    }
    e.destroy();
  }

  private updateGems(dt: number) {
    const r = this.state.stats.pickupRadius;
    let gained = 0;
    this.gems = this.gems.filter((g) => {
      const d = Phaser.Math.Distance.Between(g.x, g.y, this.player.x, this.player.y);
      if (d < 18) {
        gained += this.state.xp.add(g.getData('xp') as number);
        audio.play('kristall');
        g.destroy();
        return false;
      }
      if (d < r) {
        const a = Phaser.Math.Angle.Between(g.x, g.y, this.player.x, this.player.y);
        const v = 420 * dt;
        g.x += Math.cos(a) * v;
        g.y += Math.sin(a) * v;
      }
      return true;
    });
    if (gained > 0) {
      this.pendingLevels += gained;
      this.events.emit('levelup', gained);
    }
  }

  private contactDamage(dt: number) {
    let dps = 0;
    const st = this.state.stats;
    this.thornsMs += dt * 1000;
    const thornsNow = st.thorns > 0 && this.thornsMs >= BALANCE.thorns.intervalMs;
    if (thornsNow) this.thornsMs = 0;
    for (const e of this.activeEnemies()) {
      if (Phaser.Math.Distance.Between(e.x, e.y, this.player.x, this.player.y) < ENEMY_RADIUS[e.kind] + 13) {
        if (e.stunUntil <= this.state.timeSec) dps += e.contactDps;
        if (thornsNow) {
          this.thornHits++;
          this.damageEnemy(e, st.thorns * st.thornsMult * weaponDamageMult(st));
        }
      }
    }
    this.acidContact();
    if (dps > 0) this.hurtPlayer(dps * dt);
  }

  /** Tank: Leben kommen langsam von selbst zurück, auch im Kampf. */
  private regenerate(dt: number) {
    const s = this.state;
    if (s.stats.regen > 0 && s.hp > 0 && s.hp < s.stats.maxHp) s.hp = Math.min(s.stats.maxHp, s.hp + s.stats.regen * dt);
  }

  /** Säure, die den Spieler berührt, trifft und verschwindet; beim Dash fliegt sie durch. */
  acidContact() {
    if (this.dash.active) return;
    for (const obj of [...this.acid.getChildren()]) {
      const s = obj as Shot;
      if (s.active && Phaser.Math.Distance.Between(s.x, s.y, this.player.x, this.player.y) < 18) {
        const chance = this.state.stats.acidReflect;
        if (chance > 0 && this.rng() < chance) this.reflect(s);
        else this.hurtPlayer(s.damage * (1 - this.state.stats.acidResist));
        s.destroy();
      }
    }
  }

  /** Säurespiegel (Tank): zurück zum Schützen, sonst zum nächsten Gegner. */
  private reflect(s: Shot) {
    const target = s.from?.active ? s.from : nearest(this.player, this.activeEnemies(), BALANCE.rifle.range);
    if (target) this.fireBullet(this.player.x, this.player.y, target, s.damage * BALANCE.acidReflect.damage * weaponDamageMult(this.state.stats), { texture: 'acid' });
  }

  /** Schulterstoß und Rammbock (Tank): Dash stößt Gegner weg und macht Schaden, je Gegner einmal pro Dash. */
  private dashKnock() {
    const st = this.state.stats;
    const dmg = st.dashKnock + st.ram;
    if (!dmg || !this.dash.active) return;
    for (const e of this.activeEnemies()) {
      if (this.dashHit.has(e)) continue;
      const d = Phaser.Math.Distance.Between(e.x, e.y, this.player.x, this.player.y);
      if (d > ENEMY_RADIUS[e.kind] + 20) continue;
      this.dashHit.add(e);
      if (!isBossKind(e.kind)) this.push(e, this.player.x, this.player.y);
      if (st.ram > 0 && this.ramSavedMs < BALANCE.ram.maxPerDashMs) {
        this.ramSavedMs += BALANCE.ram.cooldownMs;
        this.dash.reduce(BALANCE.ram.cooldownMs);
      }
      this.damageEnemy(e, dmg * weaponDamageMult(st));
      if (this.ended) return;
    }
  }

  /** Fähigkeit der Klasse (Taste T oder Knopf): Geschütz, Ruf, Hitzestoß oder Blitzableiter. */
  useAbility() {
    if (!this.pack && !this.flame && !this.lightning) { this.placeTurret(); return; }
    if (this.ended || !this.scene.isActive()) return;
    this.pack?.call();
    this.flame?.vent();
    this.lightning?.placeRod();
  }

  /** Würde die Fähigkeit jetzt etwas tun? (für den Knopf am Handy) */
  get abilityReady(): boolean {
    if (this.pack) return this.pack.callIn <= 0;
    if (this.flame) return this.flame.heat.canVent;
    if (this.lightning) return this.lightning.rodIn <= 0;
    return this.state.stats.turretMax > 0;
  }

  /** Laufrichtung aus Tastatur oder Stick (Länge 1 oder 0). */
  private wish(): { x: number; y: number } {
    const k = this.keys;
    const x = (k.right.isDown || k.d.isDown ? 1 : 0) - (k.left.isDown || k.a.isDown ? 1 : 0);
    const y = (k.down.isDown || k.s.isDown ? 1 : 0) - (k.up.isDown || k.w.isDown ? 1 : 0);
    const len = Math.hypot(x, y);
    return len ? { x: x / len, y: y / len } : stick;
  }

  /** Ausweichsprung (Leertaste oder Knopf); während des Sprungs unverwundbar. */
  startDash() {
    if (this.ended || this.scene.isPaused()) return;
    const { x: vx, y: vy } = this.wish();
    if (!this.dash.tryStart(vx, vy)) return;
    this.dashHit.clear();
    this.ramSavedMs = 0;
    if (this.state.stats.dashVolley) this.fireRing();
    audio.play('dash');
    if (this.state.stats.adrenaline > 0) this.adrenalineUntil = this.state.timeSec + BALANCE.adrenalineSec;
    this.player.setAlpha(0.55);
    this.time.delayedCall(BALANCE.dash.durationMs, () => this.player.setAlpha(1));
  }

  hurtPlayer(amount: number) {
    if (this.depthDone || this.invincible || this.dash.active || this.state.timeSec < this.safeUntil) return;
    amount = damageTaken(this.state.stats, amount, this.state.hp / this.state.stats.maxHp);
    if (this.state.stats.turretShield > 0 && this.turrets.some((t) => Phaser.Math.Distance.Between(t.base.x, t.base.y, this.player.x, this.player.y) <= BALANCE.turretShieldRange)) {
      amount *= 1 - this.state.stats.turretShield;
    }
    if (this.pack) amount = this.pack.shieldPlayer(amount);
    if (this.flame) amount *= this.flame.shield;
    const left = absorb(this.shield, amount);
    this.shield = left.shield;
    amount = left.hp;
    this.state.hp = Math.max(0, this.state.hp - amount);
    const R = BALANCE.roboter;
    if (rescues(this.bot?.level ?? 0, this.rescued, this.state.hp / this.state.stats.maxHp, R.rescueBelow)) {
      this.rescued = true;
      this.state.hp = Math.max(1, this.state.hp);
      this.safeUntil = this.rescueUntil = this.state.timeSec + R.rescueSec;
      this.events.emit('hint', T.hud.rescue(R.rescueSec), '#ffcf5e');
      audio.play('levelup');
    }
    if (amount > 0) audio.play('schaden');
    this.player.setTint(0xff8080);
    this.time.delayedCall(80, () => this.player.clearTint());
  }

  /** Sekunden, die der Schutz des Grubenroboters noch hält. */
  get rescueLeft() { return Math.max(0, this.rescueUntil - this.state.timeSec); }

  /** Alle Bosse besiegt: Beute und Rekord zählen, dann hoch oder tiefer (falls schon frei). */
  private finishDepth() {
    const drop: { oreDrop: number; glowDrop?: number } = BALANCE[LAYERS[this.layer].boss];
    this.state.ore += drop.oreDrop;
    this.state.glow += drop.glowDrop ?? 0;
    if (this.depth > 0 && host().recordDepth(this.classId, this.layer, this.depth)) this.newRecord = true;
    if (!isEndlessUnlocked(host().progress)) { this.endRun('sieg'); return; }
    this.depthDone = true;
    this.state.hp = Math.max(1, this.state.hp);
  }

  private openDescend() {
    this.player.setVelocity(0, 0);
    this.scene.pause();
    this.scene.launch('descend');
  }

  /** Beute, die beim Hochfahren jetzt sicher wäre. */
  get securedOre(): number {
    return bonusOre(this.state.ore, this.danger, host().prestige.bought, awakeMult(this.awake).ore);
  }

  /** Mit allem, was man hat, in die nächste Höhle. */
  descend() {
    if (this.ended || !this.depthDone) return;
    this.ended = true;
    audio.play('aufzug');
    this.scene.stop('hud');
    const carry: Carry = {
      state: this.state, depth: this.depth + 1, danger: this.danger, awake: this.awake, runId: this.runId, secondChance: this.secondChance,
      shield: this.shield, veinsMined: this.veinsMined, newRecord: this.newRecord,
      bugs: this.pack?.count ?? 0, rescued: this.rescued,
    };
    this.scene.restart({ classId: this.classId, layer: this.layer, carry });
  }

  endRun(outcome: RunResult['outcome']) {
    if (this.ended) return;
    this.ended = true;
    const base = this.state.ore;
    const ore = this.securedOre;
    const keep = (n: number) => (outcome === 'tod' ? lootAfterDeath(n) : n);
    const glow = this.state.glow;
    const result: RunResult = {
      outcome,
      ore: keep(ore),
      bonusOre: keep(ore) - keep(base),
      timeSec: this.state.timeSec,
      kills: this.state.kills,
      level: this.state.xp.level,
      runId: this.runId,
      classId: this.classId,
      layer: this.layer,
      glow: keep(glow),
      depth: outcome === 'sieg' ? this.depth : Math.max(0, this.depth - 1),
      newRecord: this.newRecord,
    };
    this.scene.stop('hud');
    this.scene.stop('levelup');
    this.scene.stop('descend');
    this.scene.stop('pause');
    this.scene.start('result', result);
  }

  /** Nur für den Rauchtest. */
  teleport(tx: number, ty: number) {
    const c = this.tileCenter({ x: tx, y: ty });
    this.player.setPosition(c.x, c.y);
    this.player.body!.reset(c.x, c.y);
  }

  /** Nur für den Rauchtest: Alter jedes Geschosses in ms, nach id. */
  shotAges(): Record<number, number> {
    const out: Record<number, number> = {};
    for (const g of [this.bullets, this.acid]) {
      for (const o of g.getChildren()) { const s = o as Shot; if (s.active) out[s.sid] = s.age; }
    }
    return out;
  }

  snapshot() {
    return {
      hp: this.state?.hp ?? 0,
      maxHp: this.state?.stats.maxHp ?? 0,
      px: this.player?.x ?? 0,
      py: this.player?.y ?? 0,
      dashReady: this.dash?.ready ?? false,
      armor: this.state?.stats.armor ?? 0,
      gearDamage: this.gearDamage,
      level: this.state?.xp.level ?? 0,
      enemies: this.enemies?.countActive(true) ?? 0,
      timeSec: this.state?.timeSec ?? 0,
      ore: this.state?.ore ?? 0,
      bossHp: this.bosses.reduce((a, b) => a + (b.active ? b.hp : 0), 0),
      depth: this.depth,
      secondChance: this.secondChance,
      veins: this.veins?.length ?? 0,
      turretMax: this.state?.stats.turretMax ?? 0,
      grenades: this.grenadesThrown ?? 0,
      drones: this.drones?.length ?? 0,
      thornHits: this.thornHits ?? 0,
      shield: this.shield,
      veinsMined: this.veinsMined,
      embers: this.embers.length,
      bugs: this.pack?.count ?? 0,
      owned: { ...(this.state?.owned ?? {}) },
      shots: (this.bullets?.countActive(true) ?? 0) + (this.acid?.countActive(true) ?? 0),
    };
  }
}
