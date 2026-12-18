package ua.skycalm.app;
import java.io.*;import java.util.*;
/** Offline point-in-polygon lookup from the official map's published boundaries. */
public final class GeoIndex {
 public static final class Region {
  public String id,name;public int rank;double[][][] polygons;double minX=180,minY=90,maxX=-180,maxY=-90;
  boolean contains(double x,double y){
   if(x<minX||x>maxX||y<minY||y>maxY)return false;
   for(double[][] polygon:polygons){if(!ring(polygon[0],x,y))continue;boolean hole=false;for(int i=1;i<polygon.length;i++)if(ring(polygon[i],x,y)){hole=true;break;}if(!hole)return true;}return false;
  }
 }
 private final List<Region> regions=new ArrayList<>();
 public GeoIndex(InputStream input)throws IOException {
  try(DataInputStream in=new DataInputStream(new BufferedInputStream(input))){
   if(in.readInt()!=0x534B5947)throw new IOException("Invalid boundary file");
   int count=in.readInt();if(count<1||count>10000)throw new IOException("Invalid boundary count");
   for(int n=0;n<count;n++){Region r=new Region();r.id=in.readUTF();r.name=in.readUTF();r.rank=in.readInt();r.polygons=new double[in.readInt()][][];
    for(int p=0;p<r.polygons.length;p++){r.polygons[p]=new double[in.readInt()][];for(int k=0;k<r.polygons[p].length;k++){
     int points=in.readInt();double[] ring=new double[points*2];for(int i=0;i<points;i++){double x=in.readDouble(),y=in.readDouble();ring[i*2]=x;ring[i*2+1]=y;r.minX=Math.min(r.minX,x);r.maxX=Math.max(r.maxX,x);r.minY=Math.min(r.minY,y);r.maxY=Math.max(r.maxY,y);}r.polygons[p][k]=ring;
    }}regions.add(r);
   }
  }
 }
 public List<Region> all(){return Collections.unmodifiableList(regions);}
 static boolean ring(double[] ring,double x,double y){
  boolean inside=false;int n=ring.length/2;
  for(int i=0,j=n-1;i<n;j=i++){
   double xi=ring[2*i],yi=ring[2*i+1],xj=ring[2*j],yj=ring[2*j+1];
   if((yi>y)!=(yj>y)&&x<(xj-xi)*(y-yi)/(yj-yi)+xi)inside=!inside;
  }return inside;
 }
 public List<Region> at(double lat,double lon){
  List<Region> found=new ArrayList<>();for(Region r:regions)if(r.contains(lon,lat))found.add(r);
  found.sort((a,b)->Integer.compare(a.rank,b.rank));return found;
 }
 /** A point well inside a territory: the middle of the longest run on a few scan lines. */
 static double[] inside(Region r){for(int n=8;n<=128;n*=4){double best=0,bx=0,by=0;for(int k=1;k<n;k++){double y=r.minY+(r.maxY-r.minY)*k/n;int run=0;for(int i=0;i<=64;i++){double x=r.minX+(r.maxX-r.minX)*i/64;if(i<64&&r.contains(x,y))run++;else{double len=run*(r.maxX-r.minX)/64;if(len>best){best=len;bx=r.minX+(r.maxX-r.minX)*(i-(run+1)/2.0)/64;by=y;}run=0;}}}if(best>0)return new double[]{by,bx};}return null;}
 /** Oblast, district and the territory itself, the way GPS would report them. */
 public List<Region> chain(Region r){List<Region> out=new ArrayList<>();if(r.rank>1){double[] p=inside(r);if(p!=null)for(Region x:at(p[0],p[1]))if(x.rank<r.rank)out.add(x);}out.add(r);return out;}
 private String key(List<Region> r){List<String> ids=new ArrayList<>();for(Region x:r)ids.add(x.id);Collections.sort(ids);return String.join(",",ids);}
 public List<Region> locate(double lat,double lon,float accuracy)throws IOException {
  if(!Double.isFinite(lat)||!Double.isFinite(lon)||!Float.isFinite(accuracy)||accuracy<=0||accuracy>1500)throw new IOException("geo_accuracy");
  List<Region> center=at(lat,lon);if(center.isEmpty()||(center.get(0).rank!=1&&!Regions.separateCity(center.get(0).id)))throw new IOException("geo_outside");
  // The accuracy circle must not cross an administrative boundary.
  String key=key(center);double dy=accuracy/111320.0,dx=dy/Math.cos(Math.toRadians(lat));
  for(Region region:regions){
   if(region.maxX<lon-dx||region.minX>lon+dx||region.maxY<lat-dy||region.minY>lat+dy)continue;
   for(double[][] polygon:region.polygons)for(double[] ring:polygon)for(int i=0,j=ring.length-2;i<ring.length;j=i,i+=2){
    double ax=(ring[j]-lon)/dx,ay=(ring[j+1]-lat)/dy,bx=(ring[i]-lon)/dx,by=(ring[i+1]-lat)/dy;
    double vx=bx-ax,vy=by-ay,length=vx*vx+vy*vy;
    double t=length==0?0:Math.max(0,Math.min(1,-(ax*vx+ay*vy)/length));
    double x=ax+t*vx,y=ay+t*vy;if(x*x+y*y<=1)throw new IOException("geo_boundary");
   }
  }
  Set<Integer> ranks=new HashSet<>();for(Region r:center)if(!ranks.add(r.rank))throw new IOException("geo_boundary");
  return center;
 }
}

