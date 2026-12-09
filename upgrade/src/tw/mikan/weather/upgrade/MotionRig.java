package tw.mikan.weather.upgrade;

/** Procedural articulated prototype. Joint angles are degrees, independent of artwork. */
public final class MotionRig {
    public static final class Profile {
        public final float body, head, legs, tail, ear, energy;
        public final int coat, chest, markings, eyes;
        private Profile(float body,float head,float legs,float tail,float ear,float energy,int coat,int chest,int markings,int eyes){this.body=body;this.head=head;this.legs=legs;this.tail=tail;this.ear=ear;this.energy=energy;this.coat=coat;this.chest=chest;this.markings=markings;this.eyes=eyes;}
    }
    private static final Profile[] PROFILES={
        new Profile(1.03f,1.05f,.95f,1.08f,1.05f,1.15f,0xe69a43,0xfff3df,0xb66d2c,0x8d5418),
        new Profile(1.18f,.98f,.83f,1.24f,.75f,.72f,0xe8e5dd,0xfffaf5,0xb9b7b1,0x658eb7),
        new Profile(.91f,1.0f,1.13f,1.06f,1.2f,1.25f,0xa7aeb6,0xe6e8ec,0x59616e,0x72965b),
        new Profile(.86f,.94f,1.2f,1.14f,1.16f,1.3f,0x393d44,0xf7f5eb,0x202128,0xc5a339),
        new Profile(1.0f,1.11f,.89f,.95f,.96f,1.0f,0xf6e8d5,0xfffaf1,0xb36937,0x869b55),
        new Profile(.78f,.89f,1.25f,1.35f,1.4f,.8f,0xe2cfb3,0xf4e6d2,0x655147,0x4d8bad),
        new Profile(1.35f,1.2f,.78f,.84f,.84f,.62f,0xad8861,0xe2c4a0,0x65503c,0x99914a)
    };
    public static Profile profile(SceneEngine.Cat cat){return PROFILES[cat.ordinal()];}
    public static final class Pose {
        public final float[] hip = new float[4], knee = new float[4];
        public float bodyY,bodyAngle,bodyScale=1,headAngle,tailAngle,earAngle,eyeOpen=1,mouthOpen,forepawLift;
    }
    static float sin(double x){return (float)Math.sin(x);}
    static float clamp(float x,float lo,float hi){return Math.max(lo,Math.min(hi,x));}
    public static Pose sample(SceneEngine.Cat cat, SceneEngine.Action action, float phase, double seconds){
        if(!Float.isFinite(phase)||!Double.isFinite(seconds))throw new IllegalArgumentException("invalid animation time");
        float p=clamp(phase,0,1), a=(float)(p*Math.PI*2); Profile f=profile(cat); Pose o=new Pose();
        o.bodyScale=1+.015f*sin(seconds*2.4); o.tailAngle=18*sin(seconds*2.1*f.energy);o.earAngle=4*sin(seconds*3.1);
        double blink=Math.abs(seconds%4.2-.25);
        if(blink<.16)o.eyeOpen=.12f+.88f*(float)(blink/.16);
        switch(action){
        case WALK: case RUN:
            double cycle=seconds*(action==SceneEngine.Action.RUN?5.2:2.25)*f.energy*2*Math.PI;
            float stride=action==SceneEngine.Action.RUN?44:27;
            for(int i=0;i<4;i++){double q=cycle+((i==0||i==3)?0:Math.PI);o.hip[i]=stride*sin(q);o.knee[i]=Math.max(0,34*sin(q+Math.PI*.45));}
            o.bodyY=-3*Math.abs(sin(cycle));o.headAngle=3*sin(cycle);break;
        case TURN:o.bodyAngle=8*sin(a);o.headAngle=22*sin(a);break;
        case SIT:o.hip[2]=o.hip[3]=58;o.knee[2]=o.knee[3]=72;o.bodyAngle=-18;break;
        case STAND: case WAKE: o.bodyY=8*(1-p);o.hip[2]=o.hip[3]=45*(1-p);o.knee[2]=o.knee[3]=65*(1-p);break;
        case JUMP:o.bodyY=-42*4*p*(1-p);o.bodyAngle=-12*sin(a);for(int i=0;i<4;i++){o.hip[i]=26*sin(a+i);o.knee[i]=45*sin(Math.PI*p);}break;
        case STRETCH:o.bodyAngle=16*sin(Math.PI*p);o.headAngle=17*sin(Math.PI*p);o.hip[0]=o.hip[1]=-38*sin(Math.PI*p);o.bodyScale=1+.09f*sin(Math.PI*p);break;
        case ROLL:o.bodyAngle=360*p;o.bodyY=-10*sin(Math.PI*p);for(int i=0;i<4;i++)o.knee[i]=55;break;
        case KNEAD: o.hip[0]=18*sin(seconds*8);o.hip[1]=-o.hip[0];o.knee[0]=Math.max(0,35*sin(seconds*8));o.knee[1]=Math.max(0,-35*sin(seconds*8));break;
        case GROOM: case WASH: o.headAngle=22+10*sin(seconds*6);o.hip[0]=-58;o.knee[0]=60+15*sin(seconds*6);o.forepawLift=1;break;
        case WAVE:o.hip[0]=-68+12*sin(seconds*7);o.knee[0]=65+20*sin(seconds*7);o.forepawLift=1;break;
        case YAWN:o.mouthOpen=Math.max(0,sin(Math.PI*p));o.headAngle=-14*o.mouthOpen;o.eyeOpen=1-.85f*o.mouthOpen;break;
        case LOOK_UP:o.headAngle=-28*sin(Math.PI*p);break;
        case LIE: case SLEEP: case SHELTER: o.bodyY=12;for(int i=0;i<4;i++){o.hip[i]=i<2?-45:54;o.knee[i]=80;}if(action==SceneEngine.Action.SLEEP){o.eyeOpen=0;o.tailAngle=3*sin(seconds);}break;
        default:break;
        }
        return o;
    }
    private MotionRig(){}
}
