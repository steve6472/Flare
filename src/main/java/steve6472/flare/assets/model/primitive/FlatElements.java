package steve6472.flare.assets.model.primitive;

import org.jetbrains.annotations.NotNull;
import steve6472.flare.assets.model.LoadedModel;
import steve6472.flare.assets.model.element.Element;
import steve6472.flare.assets.model.element.TransformElement;
import steve6472.flare.assets.model.element.impl.GroupElement;
import steve6472.flare.assets.model.element.impl.LocatorElement;
import steve6472.flare.assets.model.element.impl.NullObjectElement;
import steve6472.flare.util.Obj;

import java.util.*;
import java.util.function.Predicate;

/**
 * Created by steve6472
 * Date: 9/12/2026
 * Project: Flare <br>
 *
 */
class FlatElements
{
    public record Entry(int id, int parentId, Element element)
    {
        @Override
        public @NotNull String toString()
        {
            return "Entry{" + "id=" + id + ", parentId=" + parentId + ", element=" + element.uuid() + '}';
        }
    }

    private static final Predicate<Element> FILTER = element ->
        element instanceof TransformElement ||
        element instanceof NullObjectElement ||
        element instanceof LocatorElement;

    public final Entry[] entries;

    /// Flattens the model elements into a 1D array holding entries with id, parentId and the element
    public FlatElements(LoadedModel model)
    {
        entries = new Entry[count(model)];
        fillEntries(model);
    }

    public Optional<Entry> getByUUID(UUID uuid)
    {
        return Arrays.stream(entries).filter(b -> b.element.uuid().equals(uuid)).findFirst();
    }

    private int count(LoadedModel model)
    {
        Obj<Integer> count = Obj.of(0);
        model.iterate(((element, _) -> {
            if (FILTER.test(element))
                count.set(count.get() + 1);
        }), false);
        return count.get();
    }

    private void fillEntries(LoadedModel model)
    {
        Queue<Element> searchGroups = new ArrayDeque<>();
        model.elements().stream()
            .filter(FILTER)
            .forEach(searchGroups::add);

        Map<Element, Integer> idMap = new HashMap<>();
        // current > parent
        Map<Element, Element> childMap = new HashMap<>();

        int counter = 0;
        while (!searchGroups.isEmpty())
        {
            Element remove = searchGroups.remove();
            int parentId = idMap.getOrDefault(childMap.get(remove), -1);
            entries[counter] = new Entry(counter, parentId, remove);
            idMap.put(remove, counter);

            counter++;

            if (remove instanceof GroupElement g)
                g.elements().stream()
                    .filter(FILTER)
                    .forEach(e -> {
                        searchGroups.add(e);
                        childMap.put(e, remove);
                    });
        }
    }

    @Override
    public String toString()
    {
        return "FlatElements{" + "entries=" + Arrays.toString(entries) + '}';
    }
}
