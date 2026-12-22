package steve6472.flare.struct.def;

import org.joml.*;
import steve6472.flare.struct.MemberData;

import java.nio.ByteBuffer;

import static org.lwjgl.vulkan.VK10.*;
import static steve6472.flare.struct.MemberData.builder;

/**
 * Created by steve6472
 * Date: 8/21/2024
 * Project: Flare <br>
 */
public interface MemberType
{
    MemberData<Vector4f> VEC_4F = builder(Vector4f.class)
        .constructor(Vector4f::new)
        .format(VK_FORMAT_R32G32B32A32_SFLOAT)
        .memcpy((buff, offset, obj) -> obj.get(offset, buff))
        .build();

    MemberData<Vector3f> VEC_3F = builder(Vector3f.class)
        .constructor(Vector3f::new)
        .format(VK_FORMAT_R32G32B32_SFLOAT)
        .memcpy((buff, offset, obj) -> obj.get(offset, buff))
        .build();

    MemberData<Vector2f> VEC_2F = builder(Vector2f.class)
        .constructor(Vector2f::new)
        .format(VK_FORMAT_R32G32_SFLOAT)
        .memcpy((buff, offset, obj) -> obj.get(offset, buff))
        .build();

    MemberData<Vector4i> VEC_4I = builder(Vector4i.class)
        .constructor(Vector4i::new)
        .format(VK_FORMAT_R32G32B32A32_SINT)
        .memcpy((buff, offset, obj) -> obj.get(offset, buff))
        .build();

    MemberData<Vector3i> VEC_3I = builder(Vector3i.class)
        .constructor(Vector3i::new)
        .format(VK_FORMAT_R32G32B32_SINT)
        .memcpy((buff, offset, obj) -> obj.get(offset, buff))
        .build();

    MemberData<Vector2i> VEC_2I = builder(Vector2i.class)
        .constructor(Vector2i::new)
        .format(VK_FORMAT_R32G32_SINT)
        .memcpy((buff, offset, obj) -> obj.get(offset, buff))
        .build();

    MemberData<Float> FLOAT = builder(Float.class)
        .constructor(() -> 0f)
        .format(VK_FORMAT_R32_SFLOAT)
        .memcpy(ByteBuffer::putFloat)
        .build();

    MemberData<Integer> INT = builder(Integer.class)
        .constructor(() -> 0)
        .format(VK_FORMAT_R32_SINT)
        .memcpy(ByteBuffer::putInt)
        .build();

    MemberData<Matrix4f> MAT_4F = builder(Matrix4f.class)
        .constructor(Matrix4f::new)
        .memcpy((buff, offset, obj) -> obj.get(offset, buff))
        .build();

    /*
     * Convenience references
     */

    MemberData<Vector2f> UV = VEC_2F;
    MemberData<Vector3f> NORMAL = VEC_3F;
}
