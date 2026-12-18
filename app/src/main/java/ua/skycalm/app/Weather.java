package ua.skycalm.app;
import org.json.*;
import java.time.*;

/**
 * Air temperature from Open-Meteo (free, no key; a weather model, not the official Ukrhydrometcenter forecast).
 * Requested for the centre of the selected territory, never for the phone's own coordinates.
 * Checked 02.12.2026: hourly.time is local Europe/Kyiv "yyyy-MM-ddTHH:mm", current.temperature_2m / apparent_temperature in °C.
 */
public final class Weather {
 public static final ZoneId KYIV=ZoneId.of("Europe/Kyiv");
 public static String url(double lat,double lon){
  return String.format(java.util.Locale.ROOT,"https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current=temperature_2m,apparent_temperature,weather_code&hourly=temperature_2m&daily=temperature_2m_max,temperature_2m_min,precipitation_sum,wind_speed_10m_max,weather_code&forecast_days=3&timezone=Europe%%2FKyiv",lat,lon);
 }
 /** One forecast day; wind in km/h (Open-Meteo default), precipitation in mm. */
 public static final class Day {public String date="";public double max=Double.NaN,min=Double.NaN,rain=Double.NaN,wind=Double.NaN;public int code=-1;}
 public static final class Data {public double now=Double.NaN,feels=Double.NaN;public int code=-1;public long[] times=new long[0];public double[] temps=new double[0];public java.util.List<Day> days=new java.util.ArrayList<>();}
 public static Data parse(String body)throws JSONException{
  JSONObject root=new JSONObject(body);Data d=new Data();JSONObject cur=root.getJSONObject("current");
  d.now=cur.getDouble("temperature_2m");d.feels=cur.optDouble("apparent_temperature",Double.NaN);d.code=cur.optInt("weather_code",-1);
  JSONObject h=root.getJSONObject("hourly");JSONArray t=h.getJSONArray("time"),v=h.getJSONArray("temperature_2m");int n=Math.min(t.length(),v.length());
  d.times=new long[n];d.temps=new double[n];
  for(int i=0;i<n;i++){d.times[i]=LocalDateTime.parse(t.getString(i)).atZone(KYIV).toInstant().toEpochMilli();d.temps[i]=v.isNull(i)?Double.NaN:v.getDouble(i);}
  JSONObject daily=root.optJSONObject("daily");
  if(daily!=null){JSONArray dt=daily.optJSONArray("time");if(dt!=null)for(int i=0;i<dt.length();i++){Day day=new Day();day.date=dt.getString(i);
   day.max=num(daily,"temperature_2m_max",i);day.min=num(daily,"temperature_2m_min",i);day.rain=num(daily,"precipitation_sum",i);day.wind=num(daily,"wind_speed_10m_max",i);double c=num(daily,"weather_code",i);day.code=Double.isNaN(c)?-1:(int)c;d.days.add(day);}}
  return d;
 }
 static double num(JSONObject o,String key,int i){JSONArray a=o.optJSONArray(key);return a==null||i>=a.length()||a.isNull(i)?Double.NaN:a.optDouble(i,Double.NaN);
 }
 /** Lowest hourly temperature within [from, to); NaN if the forecast does not cover it. */
 public static double min(Data d,long from,long to){
  double m=Double.NaN;for(int i=0;i<d.times.length;i++)if(d.times[i]>=from-3600_000L&&d.times[i]<to&&!Double.isNaN(d.temps[i])&&(Double.isNaN(m)||d.temps[i]<m))m=d.temps[i];
  return m;
 }
 public static String deg(double t){long r=Math.round(t);return (r>0?"+":r<0?"−":"")+Math.abs(r)+"°";}
 /** Frost threshold for warnings during outages. */
 public static final double FROST=-5;
}
