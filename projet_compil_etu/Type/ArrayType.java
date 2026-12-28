package Type;
import java.util.Map;

public class ArrayType extends Type{
    private Type tabType;
    
    /**
     * Constructeur
     * @param t type des éléments du tableau
     */
    public ArrayType(Type t) {
        this.tabType = t;
    }

    /**
     * Getter du type des éléments du tableau
     * @return type des éléments du tableau
     */
    public Type getTabType() {
       return tabType;
    }

    @Override
    public Map<UnknownType, Type> unify(Type t) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'unify'");
    }

    @Override
    public Type substitute(UnknownType v, Type t) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'substitute'");
    }

    @Override
    public boolean contains(UnknownType v) {
        if (tabType.equals(v)) {
            return true;
        }
        return tabType.contains(v);
    }

    public boolean equals(Object t) {
        if (t instanceof ArrayType) {
            return ((ArrayType)t).getTabType().equals(this.getTabType());
        }
        return false;
    }

    @Override
    public String toString() {
        return "Tableau de " + tabType.toString();
    }

    
}
