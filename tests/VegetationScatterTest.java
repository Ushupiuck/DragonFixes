import cc.unilock.dragonfixes.compat.rtg.VegetationScatter;
import java.util.*;

public final class VegetationScatterTest {
    private static void check(boolean b) { if (!b) throw new AssertionError(); }
    private static String key(int x,int y,int z) { return x+","+y+","+z; }

    public static void main(String[] args) {
        for (int radius=1; radius<=8; radius++) {
            for (int y : new int[]{0, 64, 255}) {
                Random expected = new Random(123456), actual = new Random(123456);
                Set<String> reference = new LinkedHashSet<>(), seen = new LinkedHashSet<>();
                for (int i=0;i<128;i++) {
                    int x=-266+expected.nextInt(radius)-expected.nextInt(radius);
                    int yy=y+expected.nextInt(4)-expected.nextInt(4);
                    int z=61+expected.nextInt(radius)-expected.nextInt(radius);
                    if (yy>=0 && yy<=255) reference.add(key(x,yy,z));
                }
                final int r=radius;
                VegetationScatter.scatter(actual,-266,y,61,128,radius,(x,yy,z)->{
                    check(Math.abs(x+266)<r && Math.abs(z-61)<r);
                    check(yy>=0 && yy<=255 && Math.abs(yy-y)<=3);
                    check(seen.add(key(x,yy,z)));
                });
                check(new ArrayList<>(reference).equals(new ArrayList<>(seen)));
                check(expected.nextLong()==actual.nextLong());
            }
        }
        int[] count={0};
        VegetationScatter.scatter(new Random(42),0,64,0,Integer.MAX_VALUE,99,(x,y,z)->count[0]++);
        check(count[0]>0 && count[0]<=128);
        count[0]=0;
        VegetationScatter.scatter(new Random(42),0,64,0,0,0,(x,y,z)->{
            check(x==0 && z==0);
            count[0]++;
        });
        check(count[0]==1);
        System.out.println("RTG vegetation scatter: historical offsets, RNG parity, bounds and unique placements passed");
    }
}
