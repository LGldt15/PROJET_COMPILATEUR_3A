package Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class FunctionType extends Type {
    private Type returnType;
    private ArrayList<Type> argsTypes;
    
    /**
     * Constructeur
     * @param returnType type de retour
     * @param argsTypes liste des types des arguments
     */
    public FunctionType(Type returnType, ArrayList<Type> argsTypes) {
        this.returnType = returnType;
        this.argsTypes = argsTypes;
    }

    /**
     * Getter du type de retour
     * @return type de retour
     */
    public Type getReturnType() {
        return returnType;
    }

    /**
     * Getter du type du i-eme argument
     * @param i entier
     * @return type du i-eme argument
     */
    public Type getArgsType(int i) {
        return argsTypes.get(i);
    }

    /**
     * Getter du nombre d'arguments
     * @return nombre d'arguments
     */
    public int getNbArgs() {
        return argsTypes.size();
    }

    @Override
    public Map<UnknownType, Type> unify(Type t) {
        if (t instanceof PrimitiveType || t instanceof UnknownType || t instanceof ArrayType) {
            return t.unify(this); //par symmétrie
        }
        if (t instanceof FunctionType) {
            FunctionType f = (FunctionType) t;
            if (f.getNbArgs() != this.getNbArgs()) { //le nombre d'arguments doit être égal
                return null;
            }
            Map<UnknownType, Type> resultMap = new HashMap<UnknownType, Type>();
            Map<UnknownType, Type> tempMap;
            for (int i = 0; i<this.getNbArgs(); i++) {
                tempMap = this.getArgsType(i).unify(f.getArgsType(i));
                if (tempMap == null) { //si un des arguments n'est pas unifiable, les fonctions ne sont pas unifiables
                    return null;
                }
                resultMap.putAll(tempMap);
            }
            tempMap = this.getReturnType().unify(f.getReturnType());
            if (tempMap == null) { //si les types de retour ne sont pas unifiable, les fonctions ne sont pas unifiables
                return null;
            }
            resultMap.putAll(tempMap);
            return resultMap;
        }
        return null;//cette ligne de code ne devrait jamais s'exécuter mais est nécessaire à la compilation de ArrayType
    }

    @Override
    public Type substitute(UnknownType v, Type t) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'substitute'");
    }

    @Override
    public boolean contains(UnknownType v) {
        for (int i = 0; i < this.getNbArgs(); i++) {
            if (this.getArgsType(i).equals(v) || this.getArgsType(i).contains(v)) {
                return true;
            }
        }
        if (this.getReturnType().equals(v) || this.getReturnType().contains(v)) {
            return true;
        }
        return false;
    }

    @Override
    public boolean equals(Object t) {
        if (t instanceof FunctionType) {
            if (this.getNbArgs() == ((FunctionType)t).getNbArgs()) {
                for (int i = 0; i < this.getNbArgs(); i++) {
                    if (!this.getArgsType(i).equals(((FunctionType)t).getArgsType(i)) ) {
                        return false;
                    }
                }
                if (!this.getReturnType().equals(((FunctionType)t).getReturnType())) {
                    return false;
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        String result = "Fonction :";
        for (int i = 0; i < this.getNbArgs(); i++) {
            result += this.getArgsType(i).toString();
            result += " ";
        }
        result += " -> ";
        result += this.getReturnType().toString();
        return result;
    }

}
