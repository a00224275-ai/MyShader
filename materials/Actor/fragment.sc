$input v_worldPos, v_normal, v_texcoord0, v_color0

#include <bgfx_shader.sh>

#define SUN_INTENSITY    1.2
#define AMBIENT_STRENGTH 0.35

void main()
{
    vec3 n = normalize(v_normal);
    vec3 sunDir = normalize(u_sunDirection);

    // 定向太阳光照
    float ndotl = max(dot(n, sunDir), 0.0);

    // 阴影采样（函数名需通过 interface 确认）
    // float shadow = sampleShadowMap(v_worldPos);
    // shadow = smoothstep(0.35, 0.65, shadow);

    vec3 directLight = vec3(1.0, 0.95, 0.85) * ndotl * SUN_INTENSITY;
    vec3 ambient = vec3(0.4, 0.5, 0.65) * AMBIENT_STRENGTH;

    vec3 texColor = texture2D(s_Texture0, v_texcoord0).rgb;
    vec3 color = texColor * (directLight + ambient);

    gl_FragColor = vec4(color, 1.0);
}
