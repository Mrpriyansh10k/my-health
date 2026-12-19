package com.personal.myhealth;

/** Offline, rounded reference servings; recipes and individual needs vary. */
final class NutritionEngine {
    static final String[] KEYS={"kcal","protein","carbs","fat","fiber"};
    static final String[] LABELS={"Calories (kcal)","Protein (g)","Carbohydrate (g)","Fat (g)","Fiber (g)"};
    static final class Food {
        final String name,unit,group; final double[] n;
        Food(String name,String unit,String group,double... n){this.name=name;this.unit=unit;this.group=group;this.n=n;}
    }
    // Rounded generic food references (USDA FDC); Indian mixed dishes are rough recipe estimates.
    static final Food[] FOODS={
        new Food("Roti (plain)","1 medium, ~30 g dry atta","grain",100,3.6,21,0.8,3),
        new Food("Dal (homemade)","100 g prepared","protein",110,6,15,3,4),
        new Food("Sabji (homemade)","100 g prepared","vegetable",80,2,10,4,3),
        new Food("White rice (cooked)","100 g cooked","grain",130,2.7,28.2,.3,.4),
        new Food("Cow milk (whole)","100 ml, approximate","dairy",63,3.3,4.9,3.4,0),
        new Food("Ghee","5 g (about 1 tsp)","fat",45,0,0,5,0),
        new Food("Egg (boiled)","1 large, ~50 g edible","protein",78,6.3,.6,5.3,0),
        new Food("Banana","100 g edible","fruit",89,1.1,22.8,.3,2.6),
        new Food("Chana (boiled)","100 g cooked","protein",164,8.9,27.4,2.6,7.6),
        new Food("Rajma (boiled)","100 g cooked","protein",127,8.7,22.8,.5,6.4),
        new Food("Lentils (plain boiled)","100 g cooked, drained","protein",116,9,20.1,.4,7.9),
        new Food("Dahi (plain whole milk)","100 g","dairy",61,3.5,4.7,3.3,0),
        new Food("Peanuts (plain)","30 g edible","protein",170,7.7,4.8,14.8,2.6),
        new Food("Paneer (full fat)","100 g, varies by milk","dairy",265,18,3,20,0),
        new Food("Poha (prepared)","100 g, recipe estimate","grain",150,3,25,4,2),
        new Food("Khichdi (prepared)","100 g, recipe estimate","grain",120,4,20,3,2),
        new Food("Bajra roti (plain)","1 medium, ~35 g flour","grain",125,3.8,23,2,3),
        new Food("Oats (dry)","40 g dry","grain",152,5.3,27,2.6,4),
        new Food("Potato (boiled)","100 g","grain",87,1.9,20.1,.1,1.8),
        new Food("Apple","100 g edible","fruit",52,.3,13.8,.2,2.4),
        new Food("Chicken breast (cooked)","100 g, skinless","protein",165,31,0,3.6,0),
        new Food("Atta (whole wheat flour)","100 g dry","grain",340,13.2,72,2.5,10.7),
        new Food("Cooking oil","5 g (about 1 tsp)","fat",45,0,0,5,0),
        new Food("Tomato","100 g raw","vegetable",18,.9,3.9,.2,1.2),
        new Food("Onion","100 g raw","vegetable",40,1.1,9.3,.1,1.7),
        new Food("Spinach (cooked)","100 g boiled","vegetable",23,3,3.8,.3,2.4),
        new Food("Jaggery","10 g, approximate","sweet",38,0,9.5,0,0)
    };
    static final double[] FACTORS={1.2,1.375,1.55,1.725};
    static final class Estimate {
        final double ree,tdee,low,high,protein; final boolean canApply;
        Estimate(double r,double t,double l,double h,double p,boolean ok){ree=r;tdee=t;low=l;high=h;protein=p;canApply=ok;}
    }
    static Estimate estimate(int age,double cm,double kg,double target,int sex,int activity,String mode){
        // Original Mifflin study sampled ages 19–78. Outside this range use manual goals.
        if(age<19||age>78||!Double.isFinite(cm)||!Double.isFinite(kg)||!Double.isFinite(target)||cm<120||cm>230||kg<30||kg>250||target<30||target>250||sex<1||sex>2||activity<0||activity>=FACTORS.length)return null;
        double ree=10*kg+6.25*cm-5*age+(sex==1?5:-161), tdee=ree*FACTORS[activity];
        double bmi=kg/Math.pow(cm/100,2), tb=target/Math.pow(cm/100,2);
        double low=tdee, high=tdee, protein=kg*(activity>=2?1.4:.8);
        boolean ok=ree>0&&tdee>=1500&&tdee<=5000&&tb>=18.5&&tb<30;
        if("Weight Gain".equals(mode)){low+=300;high+=500;ok&=target>kg;}
        else if("Weight Loss".equals(mode)){low-=300;high-=200;ok&=bmi>=25&&target<kg;}
        else if(!"Maintenance".equals(mode))ok=false;
        else ok&=bmi>=18.5;
        ok&=low>=1500&&high<=5000&&protein<=250;
        return new Estimate(ree,tdee,low,high,protein,ok);
    }
    static double[] scaled(double[] n,double q){double[] out=new double[n.length];for(int i=0;i<n.length;i++)out[i]=n[i]*q;return out;}
    static double[] perServing(double[] totals,double servings){if(!Double.isFinite(servings)||servings<=0)throw new IllegalArgumentException();return scaled(totals,1/servings);}
    static boolean valid(double x,double max){return Double.isFinite(x)&&x>=0&&x<=max;}
}
