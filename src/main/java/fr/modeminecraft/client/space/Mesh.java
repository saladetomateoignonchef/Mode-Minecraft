package fr.modeminecraft.client.space;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Petites primitives lisses (cônes, tubes, sphères, plaques) pour la fusée et les cuves. */
public final class Mesh {
    private final VertexConsumer out;
    private final PoseStack.Pose pose;
    public int light;
    public int r = 255, g = 255, b = 255, a = 255;

    public Mesh(VertexConsumer out, PoseStack.Pose pose, int light) {
        this.out = out;
        this.pose = pose;
        this.light = light;
    }

    private void vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        out.addVertex(pose, x, y, z).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, nx, ny, nz);
    }

    /** Tronc de cône d'axe vertical ; u suit le tour (de gauche à droite vu de dehors), v0 en bas, v1 en haut. */
    public void frustum(float cx, float cz, float y0, float r0, float y1, float r1, int sides, float u0, float v0, float u1, float v1) {
        float slope = (r0 - r1) / Math.max(0.001f, y1 - y0);
        float k = 1f / Mth.sqrt(1 + slope * slope);
        for (int i = 0; i < sides; i++) {
            float t0 = i / (float) sides, t1 = (i + 1) / (float) sides;
            float a0 = t0 * Mth.TWO_PI, a1 = t1 * Mth.TWO_PI;
            float c0 = Mth.cos(a0), s0 = -Mth.sin(a0), c1 = Mth.cos(a1), s1 = -Mth.sin(a1);
            float ua = Mth.lerp(t0, u0, u1), ub = Mth.lerp(t1, u0, u1);
            vertex(cx + c0 * r0, y0, cz + s0 * r0, ua, v0, c0 * k, slope * k, s0 * k);
            vertex(cx + c1 * r0, y0, cz + s1 * r0, ub, v0, c1 * k, slope * k, s1 * k);
            vertex(cx + c1 * r1, y1, cz + s1 * r1, ub, v1, c1 * k, slope * k, s1 * k);
            vertex(cx + c0 * r1, y1, cz + s0 * r1, ua, v1, c0 * k, slope * k, s0 * k);
        }
    }

    /** Disque horizontal. */
    public void disc(float cx, float y, float cz, float radius, int sides, float u, float v, float size, boolean up) {
        float ny = up ? 1 : -1;
        for (int i = 0; i < sides; i += 2) {
            float a0 = i * Mth.TWO_PI / sides, a1 = (i + 1) * Mth.TWO_PI / sides, a2 = (i + 2) * Mth.TWO_PI / sides;
            vertex(cx, y, cz, u + size / 2, v + size / 2, 0, ny, 0);
            for (float ang : new float[]{a0, a1, a2}) {
                float c = Mth.cos(ang), s = -Mth.sin(ang);
                vertex(cx + c * radius, y, cz + s * radius, u + size * (0.5f + c / 2), v + size * (0.5f + s / 2), 0, ny, 0);
            }
        }
    }

    /** Tube entre deux points quelconques (jambes, vérins, conduites, jambes de force). */
    public void tube(Vector3f from, Vector3f to, float radius, int sides, float u0, float v0, float size) {
        Vector3f axis = new Vector3f(to).sub(from);
        if (axis.lengthSquared() < 1e-5f) {
            return;
        }
        axis.normalize();
        Vector3f side = Math.abs(axis.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f p = new Vector3f(axis).cross(side).normalize();
        Vector3f q = new Vector3f(axis).cross(p).normalize();
        for (int i = 0; i < sides; i++) {
            float a0 = i * Mth.TWO_PI / sides, a1 = (i + 1) * Mth.TWO_PI / sides;
            Vector3f n0 = new Vector3f(p).mul(Mth.cos(a0)).add(new Vector3f(q).mul(Mth.sin(a0)));
            Vector3f n1 = new Vector3f(p).mul(Mth.cos(a1)).add(new Vector3f(q).mul(Mth.sin(a1)));
            float ua = u0 + size * i / sides, ub = u0 + size * (i + 1) / sides;
            vertex(from.x + n0.x * radius, from.y + n0.y * radius, from.z + n0.z * radius, ua, v0 + size, n0.x, n0.y, n0.z);
            vertex(from.x + n1.x * radius, from.y + n1.y * radius, from.z + n1.z * radius, ub, v0 + size, n1.x, n1.y, n1.z);
            vertex(to.x + n1.x * radius, to.y + n1.y * radius, to.z + n1.z * radius, ub, v0, n1.x, n1.y, n1.z);
            vertex(to.x + n0.x * radius, to.y + n0.y * radius, to.z + n0.z * radius, ua, v0, n0.x, n0.y, n0.z);
        }
    }

    /** Quadrilatère texturé quelconque (coins dans l'ordre). */
    public void quad(Vector3f p0, Vector3f p1, Vector3f p2, Vector3f p3, float u0, float v0, float u1, float v1) {
        Vector3f n = new Vector3f(p1).sub(p0).cross(new Vector3f(p3).sub(p0));
        if (n.lengthSquared() > 1e-8f) {
            n.normalize();
        }
        vertex(p0.x, p0.y, p0.z, u0, v0, n.x, n.y, n.z);
        vertex(p1.x, p1.y, p1.z, u1, v0, n.x, n.y, n.z);
        vertex(p2.x, p2.y, p2.z, u1, v1, n.x, n.y, n.z);
        vertex(p3.x, p3.y, p3.z, u0, v1, n.x, n.y, n.z);
    }

    /** Boîte alignée sur les axes. */
    public void box(float x0, float y0, float z0, float x1, float y1, float z1, float u, float v, float size) {
        Vector3f a = new Vector3f(x0, y0, z0), bb = new Vector3f(x1, y0, z0), c = new Vector3f(x1, y0, z1), d = new Vector3f(x0, y0, z1);
        Vector3f e = new Vector3f(x0, y1, z0), f = new Vector3f(x1, y1, z0), gg = new Vector3f(x1, y1, z1), h = new Vector3f(x0, y1, z1);
        float u1 = u + size, v1 = v + size;
        quad(e, f, bb, a, u, v, u1, v1);
        quad(gg, h, d, c, u, v, u1, v1);
        quad(f, gg, c, bb, u, v, u1, v1);
        quad(h, e, a, d, u, v, u1, v1);
        quad(h, gg, f, e, u, v, u1, v1);
        quad(a, bb, c, d, u, v, u1, v1);
    }

    public void sphere(float cx, float cy, float cz, float radius, int lat, int lon) {
        for (int j = 0; j < lat; j++) {
            float p0 = -Mth.HALF_PI + Mth.PI * j / lat, p1 = -Mth.HALF_PI + Mth.PI * (j + 1) / lat;
            for (int i = 0; i < lon; i++) {
                float t0 = i * Mth.TWO_PI / lon, t1 = (i + 1) * Mth.TWO_PI / lon;
                float[][] c = {{t0, p0, i, j}, {t1, p0, i + 1, j}, {t1, p1, i + 1, j + 1}, {t0, p1, i, j + 1}};
                for (float[] k : c) {
                    float nx = Mth.cos(k[1]) * Mth.cos(k[0]), ny = Mth.sin(k[1]), nz = -Mth.cos(k[1]) * Mth.sin(k[0]);
                    vertex(cx + nx * radius, cy + ny * radius, cz + nz * radius, k[2] / lon, 1 - k[3] / lat, nx, ny, nz);
                }
            }
        }
    }
}
