import Phaser from 'phaser';

/** Bilder zum Wiederverwenden, wenn jedes Mal neu entschieden wird, was zu sehen ist: begin, put …, end. */
export class Pool {
  private list: Phaser.GameObjects.Image[] = [];
  private n = 0;

  constructor(private scene: Phaser.Scene, private key: string, private depth: number, private add = false) {}

  begin() { this.n = 0; }

  put(x: number, y: number): Phaser.GameObjects.Image {
    let o = this.list[this.n];
    if (!o) {
      o = this.scene.add.image(0, 0, this.key).setDepth(this.depth);
      if (this.add) o.setBlendMode(Phaser.BlendModes.ADD);
      this.list.push(o);
    }
    this.n++;
    return o.setPosition(x, y).setVisible(true);
  }

  end() { for (let i = this.n; i < this.list.length; i++) this.list[i].setVisible(false); }
}
