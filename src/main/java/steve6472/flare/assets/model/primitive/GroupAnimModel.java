package steve6472.flare.assets.model.primitive;

import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import steve6472.flare.assets.model.LoadedModel;
import steve6472.flare.assets.model.animation.Animation;
import steve6472.flare.assets.model.element.Element;
import steve6472.flare.assets.model.element.impl.GroupElement;
import steve6472.flare.assets.model.element.impl.LocatorElement;
import steve6472.flare.assets.model.element.impl.NullObjectElement;

import java.util.*;
import java.util.function.Predicate;

/**
 * Created by steve6472
 * Date: 9/11/2026
 * Project: Flare <br>
 *
 */
class GroupAnimModel
{
    public record Bone(int id, int parentId, UUID uuid, Vector3f pivot, List<UUID> nonAnimatorGroups)
    {
        public Bone(int id, int parentId, UUID uuid)
        {
            this(id, parentId, uuid, new Vector3f(), new ArrayList<>());
        }

        @Override
        public @NotNull String toString()
        {
            return "Bone{" + "id=" + id + ", parentId=" + parentId + ", uuid=" + uuid + ", nonAnimatorGroups=" + nonAnimatorGroups + '}';
        }
    }

    private static final Predicate<Element> IS_ANIMATED = element ->
        element instanceof GroupElement ||
        element instanceof NullObjectElement ||
        element instanceof LocatorElement;

    private final Bone[] entries;
    private final Set<UUID> allAnimated;

    public GroupAnimModel(LoadedModel model, FlatElements flatElements)
    {
        Set<UUID> animatedGroups = getAnimatedGroups(model, flatElements);
        entries = new Bone[animatedGroups.size()];
        if (entries.length == 0)
        {
            allAnimated = null;
            return;
        }
        fillEntries(model, animatedGroups);
        allAnimated = fillAllAnimated();
    }

    private Set<UUID> getAnimatedGroups(LoadedModel loadedModel, FlatElements flatElements)
    {
        Set<UUID> groups = new HashSet<>();
        for (Animation a : loadedModel.animations())
            groups.addAll(a.animators().keySet());
        // Filter out "effects"
        groups = new HashSet<>(groups.stream().filter(u -> flatElements.getByUUID(u).isPresent()).toList());
        return groups;
    }

    private void fillEntries(LoadedModel model, Set<UUID> animatedGroups)
    {
        Queue<Element> searchGroups = new ArrayDeque<>();
        model.elements().stream()
            .filter(IS_ANIMATED)
            .forEach(searchGroups::add);

        Map<Element, Integer> idMap = new HashMap<>();
        // current > parent
        Map<Element, Element> childMap = new HashMap<>();

        int counter = 0;
        while (!searchGroups.isEmpty())
        {
            Element remove = searchGroups.remove();
//            System.out.println("\n---- Current bone: " + remove.name());
            int parentId = idMap.getOrDefault(childMap.get(remove), -1);

            if (!animatedGroups.contains(remove.uuid()))
            {
                // If no parent id exists then the root group is non-animating and can be ignored
                if (parentId != -1)
                {
                    entries[parentId].nonAnimatorGroups.add(remove.uuid());
                    idMap.put(remove, parentId);
                }
            } else
            {
//                System.out.println("Adding bone " + remove.name() + " at index " + counter + " with parent " + parentId);
                entries[counter] = new Bone(counter, parentId, remove.uuid());

                if (remove instanceof GroupElement ge)
                    entries[counter].pivot.set(ge.origin());

                idMap.put(remove, counter);
                counter++;
            }

            if (remove instanceof GroupElement ge)
            {
                ge.elements().stream()
                    .filter(IS_ANIMATED)
                    .forEach(e -> {
                        searchGroups.add(e);
                        childMap.put(e, remove);
                    });
            }
        }
    }

    private Set<UUID> fillAllAnimated()
    {
        Set<UUID> set = new HashSet<>();
        for (GroupAnimModel.Bone entry : entries)
        {
            set.add(entry.uuid());
            set.addAll(entry.nonAnimatorGroups());
        }
        return set;
    }

    public Bone[] entries()
    {
        return entries;
    }

    public Set<UUID> getAllAnimated()
    {
        return allAnimated;
    }

    @Override
    public String toString()
    {
        return "GroupAnimModel{" + "entries=" + Arrays.toString(entries) + '}';
    }
}
