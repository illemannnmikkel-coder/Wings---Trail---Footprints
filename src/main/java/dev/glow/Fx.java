package dev.glow;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** One full-bright, soft-edged point of light that follows a path. */
public class Fx extends SingleQuadParticle {
    public interface Path {
        /** Returns the new position and may change the look of the particle. */
        Vec3 at(Fx fx);
    }

    private final SingleQuadParticle.Layer layer;
    private final Path path;
    public long lastTick = Glow.ticks;

    private Fx(ClientLevel level, Vec3 start, TextureAtlasSprite sprite, Path path, int life) {
        super(level, start.x, start.y, start.z, sprite);
        this.layer = SingleQuadParticle.Layer.bySprite(sprite);
        this.path = path;
        this.lifetime = life;
        this.hasPhysics = false;
    }

    public static Fx spawn(ClientLevel level, String texture, Vec3 start, int life, Path path) {
        Minecraft client = Minecraft.getInstance();
        TextureAtlasSprite sprite = client.getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES)
                .getSprite(Identifier.fromNamespaceAndPath("glow", "particle/" + texture));
        Fx fx = new Fx(level, start, sprite, path, life);
        Vec3 first = path.at(fx); // sets size and colour before the first frame
        fx.setPos(first.x, first.y, first.z);
        fx.xo = first.x;
        fx.yo = first.y;
        fx.zo = first.z;
        client.particleEngine.add(fx);
        return fx;
    }

    /** whiten: 0 keeps the colour, 1 is pure white. */
    public void look(int rgb, float whiten, float size, float opacity) {
        float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, b = (rgb & 255) / 255f;
        setColor(r + (1 - r) * whiten, g + (1 - g) * whiten, b + (1 - b) * whiten);
        setAlpha(opacity);
        quadSize = size;
    }

    public int age() {
        return age;
    }

    public float fade() {
        return (float) Math.sin(Math.PI * Math.min(1f, age / (float) lifetime));
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        lastTick = Glow.ticks;
        if (++age >= lifetime) {
            remove();
            return;
        }
        Vec3 next = path.at(this);
        setPos(next.x, next.y, next.z);
    }

    @Override
    public SingleQuadParticle.Layer getLayer() {
        return layer;
    }

    @Override
    public int getLightCoords(float partialTick) {
        return 0xF000F0; // always fully lit, so it glows at night
    }
}
