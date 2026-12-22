package steve6472.flare.assets.model;

import org.joml.Vector3f;

import java.util.UUID;

public record ModelBoneDebug(UUID uuid, int index, int parent, Vector3f pivot, String name) implements ModelBone
{

}