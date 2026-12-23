import ru.death.chaosshard.structure.bp.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;

/** Проверка и картинки столицы без игры: java CapitalPreview <папка>. См. docs/stroyki/README.md */
public class CapitalPreview {
    static int color(String s) {
        String n = s.replaceAll("\\[.*", "").replace("minecraft:", "");
        String[] dye = {"white:e8ecec","orange:f07613","yellow:f8c627","lime:70b919","blue:35399d","red:a02722","green:546d1b","purple:792aac","cyan:158991","gray:3e4447","brown:724728"};
        if (n.equals("wool")||n.equals("concrete")||n.equals("carpet")||n.contains("glass_pane")||n.equals("stained_hardened_clay"))
            for (String d: dye) if (s.contains("color="+d.split(":")[0]+"]")||s.contains("color="+d.split(":")[0]+",")) return n.endsWith("clay")?0xd1b2a1:Integer.parseInt(d.split(":")[1],16);
        if (n.startsWith("quartz")||s.contains("variant=quartz")) return 0xece6df;
        if (n.contains("gold")) return 0xf9d849; if (n.contains("glowstone")) return 0xffd98a;
        if (n.equals("grass")) return 0x6f9a45; if (n.contains("leaves")) return 0x3f7a2a; if (n.equals("water")) return 0x3f76e4;
        if (n.startsWith("brick")) return 0x96614f; if (n.startsWith("stone_brick")||n.equals("stonebrick")) return s.contains("mossy")?0x6e7a5f:0x7a7a7a;
        if (n.startsWith("cobble")||n.startsWith("stone")||n.equals("gravel")||n.equals("furnace")||n.equals("anvil")||n.contains("iron")||n.equals("cauldron")) return 0x888888;
        if (s.contains("dark_oak")) return 0x4a3018; if (s.contains("spruce")) return 0x73552f; if (s.contains("birch")) return 0xc5b27a;
        if (n.contains("sand")) return 0xdbd3a0; if (n.contains("barrier")) return 0xfff3a0; if (n.equals("hay_block")) return 0xb8961d; if (n.equals("pumpkin")) return 0xc97516;
        if (n.equals("melon_block")) return 0x7a961f; if (n.equals("bed")) return 0xa02722; if (n.contains("dirt")) return 0x79553a;
        return 0xa58754;
    }
    static int sh(int c,double k){int r=(int)Math.min(255,((c>>16)&255)*k),g=(int)Math.min(255,((c>>8)&255)*k),b=(int)Math.min(255,(c&255)*k);return 0xff000000|r<<16|g<<8|b;}
    /** Изометрия с юго-западного угла чертежа (ворота ближе к зрителю). yMax срезает верх. */
    static void iso(Blueprint b,String f,int x0,int x1,int z0,int z1,int yMin,int yMax,int s) throws Exception {
        int W=(x1-x0+z1-z0+4)*s, Hh=((x1-x0+z1-z0)*s/2)+(yMax-yMin+4)*s+40;
        BufferedImage im=new BufferedImage(W,Hh,BufferedImage.TYPE_INT_RGB); Graphics2D g=im.createGraphics(); g.setColor(new Color(0xbfd8ee)); g.fillRect(0,0,W,Hh);
        int ox=(x1-x0+2)*s, oy=Hh-20;
        for(int z=z1;z>=z0;z--)for(int x=x1;x>=x0;x--)for(int y=yMin;y<=yMax;y++){
            String t=b.get(x,y,z); if(t==null||t.equals(Blueprint.AIR))continue; String n=t.replaceAll("\\[.*","");
            int c=color(t); double h=n.endsWith("slab")?.5:n.endsWith("carpet")?.1:1; double ins=(n.endsWith("fence")||n.contains("torch")||n.endsWith("wall")||n.contains("rod"))?.35:0;
            int px=ox+(z-z0-(x-x0))*s, py=oy-(x-x0+z-z0)*s/2-(y-yMin)*s; int hh=(int)(h*s), w=(int)(s*(1-ins));
            g.setColor(new Color(sh(c,1.05))); g.fillPolygon(new int[]{px,px+w,px,px-w},new int[]{py-hh,py-w/2-hh,py-w-hh,py-w/2-hh},4);
            g.setColor(new Color(sh(c,.82))); g.fillPolygon(new int[]{px,px-w,px-w,px},new int[]{py,py-w/2,py-w/2-hh,py-hh},4);
            g.setColor(new Color(sh(c,.64))); g.fillPolygon(new int[]{px,px+w,px+w,px},new int[]{py,py-w/2,py-w/2-hh,py-hh},4);
        }
        javax.imageio.ImageIO.write(im,"png",new java.io.File(f));
    }
    static void plan(Blueprint b,String f,int x0,int x1,int z0,int z1,int y,int s) throws Exception {
        BufferedImage im=new BufferedImage((x1-x0+1)*s,(z1-z0+1)*s,1); Graphics2D g=im.createGraphics();
        for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++){ int c=0xff101010; for(int k=y;k>=y-1;k--){String t=b.get(x,k,z); if(t!=null&&!t.equals(Blueprint.AIR)){c=sh(color(t),k==y?1:.45);break;}}
            g.setColor(new Color(c)); g.fillRect((x-x0)*s,(z1-z)*s,s,s);}
        for(Blueprint.Mark m:b.guards) if(m.y==y){g.setColor(Color.RED);g.fillOval((m.x-x0)*s+1,(z1-m.z)*s+1,s-2,s-2);}
        for(Blueprint.Mark m:b.marks) if(m.y==y&&m.kind.equals("citizen")){g.setColor(Color.GREEN);g.fillOval((m.x-x0)*s+1,(z1-m.z)*s+1,s-2,s-2);}
        javax.imageio.ImageIO.write(im,"png",new java.io.File(f));
    }
    public static void main(String[] a) throws Exception {
        long t=System.nanoTime(); Blueprint b=Capital.build(new Random(7)); int[] bb=b.bounds();
        System.out.println("блоков "+b.blocks.size()+" размер "+Arrays.toString(bb)+" мс "+(System.nanoTime()-t)/1000000);
        Map<String,Integer> k=new TreeMap<>(); for(Blueprint.Mark m:b.guards)k.merge(m.kind,1,Integer::sum); for(Blueprint.Mark m:b.marks)k.merge(m.kind,1,Integer::sum); for(Blueprint.Mark m:b.chests)k.merge("chest "+m.kind,1,Integer::sum); System.out.println(k);
        for(int seed=0;seed<(a.length>1?1:6);seed++){ List<String> p=new BlueprintCheck(Capital.build(new Random(seed))).from(0,1,-61).problems(); System.out.println("зерно "+seed+": замечаний "+p.size()); if(seed==0) for(String s:p.subList(0,Math.min(60,p.size()))) System.out.println("  "+s);}
        if(a.length>0){ iso(b,a[0]+"/gorod.png",bb[0],bb[3],bb[2],bb[5],0,bb[4],7);
            iso(b,a[0]+"/zamok.png",-36,36,4,54,0,bb[4],12);
            plan(b,a[0]+"/plan1.png",-65,65,-65,65,1,8); plan(b,a[0]+"/zamok1.png",-35,35,4,54,4,14); plan(b,a[0]+"/zamok2.png",-35,35,4,54,10,14); plan(b,a[0]+"/podval.png",-20,21,36,51,-3,20);}
    }
}
