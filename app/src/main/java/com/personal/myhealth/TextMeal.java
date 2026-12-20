package com.personal.myhealth;

import java.util.*;
import java.util.regex.*;

/** Strict, offline quantity parser. No invented portions or unrecognized ingredients. */
final class TextMeal {
    static final Pattern ITEM=Pattern.compile("^([0-9]{1,4}(?:\\.[0-9]{1,2})?)\\s*(?:(grams?|gm|g|ml|pieces?|pcs|pc|tsp|teaspoons?)\\s+)?([a-z ]+)$");
    static final class Part {
        final NutritionEngine.Food food;final double servings;final double[] totals;
        Part(NutritionEngine.Food f,double q){food=f;servings=q;totals=NutritionEngine.scaled(f.n,q);}
    }
    static final class Ref{final int index;final String unit;final double amount;Ref(int i,String u,double n){index=i;unit=u;amount=n;}}
    static Ref ref(String name){switch(name){
        case "roti":case "rotis":case "chapati":case "chapatis":case "phulka":return new Ref(0,"piece",1);
        case "dal":case "daal":return new Ref(1,"g",100);
        case "sabji":case "sabzi":case "subji":case "subzi":return new Ref(2,"g",100);
        case "rice":case "chawal":case "cooked rice":return new Ref(3,"g",100);
        case "milk":case "doodh":case "dudh":return new Ref(4,"ml",100);
        case "ghee":case "gee":return new Ref(5,"g",5);
        case "egg":case "eggs":case "anda":case "ande":case "boiled egg":case "boiled eggs":return new Ref(6,"piece",1);
        case "banana":case "kela":return new Ref(7,"g",100);
        case "chana":case "boiled chana":return new Ref(8,"g",100);
        case "rajma":return new Ref(9,"g",100);
        case "dahi":case "curd":return new Ref(11,"g",100);
        case "peanuts":case "mungfali":return new Ref(12,"g",30);
        case "paneer":return new Ref(13,"g",100);
        case "poha":return new Ref(14,"g",100);
        case "khichdi":return new Ref(15,"g",100);
        case "bajra roti":return new Ref(16,"piece",1);
        case "oats":return new Ref(17,"g",40);
        case "aloo":case "boiled potato":return new Ref(18,"g",100);
        case "apple":case "seb":return new Ref(19,"g",100);
        case "chicken breast":return new Ref(20,"g",100);
        case "atta":return new Ref(21,"g",100);
        case "oil":case "tel":return new Ref(22,"g",5);
        case "tomato":case "tamatar":return new Ref(23,"g",100);
        case "onion":case "pyaz":return new Ref(24,"g",100);
        case "palak":case "spinach":return new Ref(25,"g",100);
        case "gud":case "jaggery":return new Ref(26,"g",10);
        default:throw new IllegalArgumentException("Unknown food: "+name);
    }}
    static String unit(String s){if(s==null)return "";if(s.equals("g")||s.startsWith("gram")||s.equals("gm"))return "g";if(s.equals("ml"))return s;if(s.equals("tsp")||s.startsWith("teaspoon"))return "tsp";return "piece";}
    static List<Part> parse(String text){
        if(text==null||text.trim().isEmpty()||text.length()>400)throw new IllegalArgumentException("Enter a meal (max 400 characters)");
        String normalized=text.toLowerCase(Locale.ROOT).trim().replaceAll("\\b(plus|and|aur)\\b","+");String[] words={"one","two","three","four","five","six","seven","eight","nine","ten","ek","do","teen","char","paanch"};int[] nums={1,2,3,4,5,6,7,8,9,10,1,2,3,4,5};for(int i=0;i<words.length;i++)normalized=normalized.replaceAll("(^|[+,\\n]\\s*)"+words[i]+"\\s+","$1"+" "+nums[i]+" ");String[] pieces=normalized.split("[+,\\n]",-1);if(pieces.length>12)throw new IllegalArgumentException("Max 12 ingredients");
        List<Part> out=new ArrayList<>();for(String piece:pieces){Matcher m=ITEM.matcher(piece.trim().replaceAll("\\s+"," "));if(!m.matches())throw new IllegalArgumentException("Use quantity + food, e.g. 150 g dal. Check: "+piece.trim());
            double n=Double.parseDouble(m.group(1));String u=unit(m.group(2));Ref r=ref(m.group(3).trim());
            if(u.isEmpty()&&r.unit.equals("piece"))u="piece";
            if(u.equals("tsp")&&(r.index==5||r.index==22)){n*=5;u="g";}
            if(!u.equals(r.unit))throw new IllegalArgumentException("Specify "+r.unit+" for "+m.group(3));
            double servings=n/r.amount;if(!Double.isFinite(servings)||servings<.01||servings>50)throw new IllegalArgumentException("Check quantity for "+m.group(3));
            out.add(new Part(NutritionEngine.FOODS[r.index],servings));
        }return out;
    }
}
