$input v_worldPos, v_normal, v_texcoord0, v_color0

#include <bgfx_shader.sh>

// ===== 可调参数 =====
#define WAVE_SPEED      0.85
#define WAVE_AMP_1      0.055
#define WAVE_AMP_2      0.028
#define WAVE_FREQ_1     0.38
#define WAVE_FREQ_2     0.71
#define FRESNEL_POWER   4.2
#define SPEC_POWER      160.0
#define SPEC_INTENSITY  1.6
#define WATER_SHALLOW   vec3(0.08, 0.42, 0.52)
#define WATER_DEEP      vec3(0.01, 0.08, 0.18)
#define CAUSTIC_STRENGTH 0.55

// 多层波浪：两组不同方向的余弦波叠加
float waveHeight(vec2 p, float t)
{
    float w1 = sin(p.x * WAVE_FREQ_1 + t * WAVE_SPEED)
             * cos(p.y * WAVE_FREQ_1 * 0.82 + t * WAVE_SPEED * 0.73);
    float w2 = sin((p.x * 0.58 + p.y * 0.81) * WAVE_FREQ_2 - t * WAVE_SPEED * 1.35);
    return w1 * WAVE_AMP_1 + w2 * WAVE_AMP_2;
}

// 法线扰动：有限差分近似
vec3 waveNormal(vec2 p, float t)
{
    float eps = 0.08;
    float hL = waveHeight(p - vec2(eps, 0.0), t);
    float hR = waveHeight(p + vec2(eps, 0.0), t);
    float hD = waveHeight(p - vec2(0.0, eps), t);
    float hU = waveHeight(p + vec2(0.0, eps), t);
    return normalize(vec3(hL - hR, 2.0 * eps, hD - hU));
}

void main()
{
    float t = u_time * WAVE_SPEED;
    vec2 p = v_worldPos.xz;

    vec3 n = waveNormal(p, t);

    // 菲涅尔：掠射角反射强，俯视透明
    vec3 viewDir = normalize(u_viewPosition - v_worldPos);
    float fresnel = pow(1.0 - max(dot(viewDir, n), 0.0), FRESNEL_POWER);

    // 天空反射近似
    vec3 skyReflect = mix(vec3(0.25, 0.45, 0.75), vec3(0.85, 0.92, 1.0),
                          n.y * 0.5 + 0.5);

    // 太阳/月亮高光
    vec3 sunDir = normalize(u_sunDirection);
    vec3 halfVec = normalize(sunDir + viewDir);
    float spec = pow(max(dot(n, halfVec), 0.0), SPEC_POWER) * SPEC_INTENSITY;

    // 深度渐变
    float depthF = clamp(length(v_worldPos - u_viewPosition) / 40.0, 0.0, 1.0);
    vec3 baseColor = mix(WATER_SHALLOW, WATER_DEEP, depthF);

    // 程序化焦散（近似）
    float c1 = sin(p.x * 5.0 + t * 1.8) * sin(p.y * 5.0 - t * 1.3);
    float c2 = sin((p.x + p.y) * 3.5 + t * 2.2);
    float caustic = pow(max(c1 * 0.5 + c2 * 0.5, 0.0), 2.0) * CAUSTIC_STRENGTH;

    vec3 color = mix(baseColor, skyReflect, fresnel * 0.65)
               + spec * vec3(1.0, 0.96, 0.88)
               + caustic * vec3(0.15, 0.75, 0.85);

    float alpha = mix(0.55, 0.92, depthF);

    gl_FragColor = vec4(color, alpha);
}
