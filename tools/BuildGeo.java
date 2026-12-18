import java.io.*;import java.nio.file.*;import org.json.*;
public class BuildGeo {
 public static void main(String[] args)throws Exception{
  JSONArray ff=new JSONObject(Files.readString(Path.of(args[0]))).getJSONArray("features");
  try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(args[1])))){
   out.writeInt(0x534B5947);out.writeInt(ff.length());
   for(int i=0;i<ff.length();i++){
    JSONObject f=ff.getJSONObject(i),p=f.getJSONObject("properties"),g=f.getJSONObject("geometry");
    out.writeUTF(p.getString("regionId"));out.writeUTF(p.getString("name"));out.writeInt(p.getInt("rank"));
    JSONArray coordinates=g.getJSONArray("coordinates"),polygons;
    if(g.getString("type").equals("Polygon"))polygons=new JSONArray().put(coordinates);
    else if(g.getString("type").equals("MultiPolygon"))polygons=coordinates;else throw new IOException("Unsupported geometry");
    out.writeInt(polygons.length());
    for(int a=0;a<polygons.length();a++){JSONArray rings=polygons.getJSONArray(a);out.writeInt(rings.length());
     for(int b=0;b<rings.length();b++){JSONArray ring=rings.getJSONArray(b);out.writeInt(ring.length());for(int k=0;k<ring.length();k++){JSONArray xy=ring.getJSONArray(k);out.writeDouble(xy.getDouble(0));out.writeDouble(xy.getDouble(1));}}
    }
   }
  }System.out.println("Wrote "+ff.length()+" administrative boundaries");
 }
}
