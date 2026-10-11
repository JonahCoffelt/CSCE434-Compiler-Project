package types;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class TypeList extends Type implements Iterable<Type> {

    private final List<Type> list;

    public TypeList () {
        list = new ArrayList<>();
    }

    public void append (Type type) {
        list.add(type);
    }

    public List<Type> getList () {
        return list;
    }

    @Override
    public Iterator<Type> iterator () {
        return list.iterator();
    }

    public boolean equivalent(TypeList that) {
        if (that == null || list.size() != that.list.size()) {
            return false;
        }

        // check all types
        for (int i = 0; i < list.size(); i++) {
            Type a = list.get(i);
            Type b = that.list.get(i);

            if (!a.getClass().equals(b.getClass())) {
                return false;
            }
            
            if (a instanceof ArrayType aa && b instanceof ArrayType bb) {
                if (!aa.equivalent(bb)) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Type t : list) {
            if (!first) {
                sb.append(',');
            }
            sb.append(t);
            first = false;
        }
        return sb.toString();
    }

    // TODO more helper here
}