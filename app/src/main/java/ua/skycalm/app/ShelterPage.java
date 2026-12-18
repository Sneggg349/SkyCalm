package ua.skycalm.app;

/**
 * HTML for the shelter map. Leaflet (BSD-2, assets/leaflet.js, licence in assets/leaflet-LICENSE.txt) is bundled; only the OpenStreetMap base tiles
 * come from the internet. Records are passed in as JSON rows: [kind, lat, lon, title, address, hours, access, flags, id];
 * a row with an id holds only coordinates, its record is requested from the app when tapped.
 */
public final class ShelterPage {
 /** Keeps the JSON from closing the script element. */
 static String safe(String json){return json.replace("</","<\\/");}
 public static String html(String data,String text,String center,String view,boolean kyiv,boolean dark,String bg){
  return "<!DOCTYPE html><html><head><meta charset=\"utf-8\">"
   +"<meta name=\"viewport\" content=\"width=device-width,initial-scale=1,maximum-scale=1\">"
   +"<link rel=\"stylesheet\" href=\"leaflet.css\">"
   +"<style>html,body,#m{height:100%;margin:0;background:"+bg+"}.leaflet-popup-content{font:14px/1.4 sans-serif}"
   +".leaflet-control-layers{font:13px sans-serif}.dot{display:inline-block;width:10px;height:10px;border-radius:5px;margin-right:4px}"
   +(dark?".leaflet-tile-pane{filter:invert(1) hue-rotate(180deg) brightness(.9) contrast(.9)}":"")+"</style>"
   +"</head><body><div id=\"m\"></div><script src=\"leaflet.js\"></script><script>\n"
   +"var D="+safe(data)+",T="+safe(text)+",C="+center+",DARK="+dark+";\n"
   +"var map=L.map('m',{preferCanvas:true});\n"
   +"L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',"
   +"{maxZoom:19,attribution:'&copy; <a href=\"https://www.openstreetmap.org/copyright\">OpenStreetMap</a>'}).addTo(map);\n"
   +"var col=['#4f8fff','#f5b94b','#3cc8d8'],groups=[L.layerGroup(),L.layerGroup(),L.layerGroup()];\n"
   +"function esc(s){return String(s).replace(/[&<>\"]/g,function(c){return{'&':'&amp;','<':'&lt;','>':'&gt;','\"':'&quot;'}[c];});}\n"
   +"function go(r){return '<br><a href=\"https://www.google.com/maps/dir/?api=1&amp;travelmode=walking&amp;destination='+r[1]+','+r[2]+'\">'+esc(T.route)+' &#8599;</a>';}\n"
   +"function full(p,r){if(r.h){p.setContent(r.h);return;}p.setContent(esc(T.wait)+go(r));fetch('spot/'+r[8]).then(function(x){return x.json();}).then(function(x){\n"
   +" if(x.error){p.setContent(esc(T.offline)+go(r));return;}if(x.hidden){r.h=esc(T.hidden);p.setContent(r.h);return;}\n"
   +" var m=[];if(x.t)m.push(esc(x.t));if(x.h)m.push(esc(x.h));if(x.w)m.push(esc(T.access));if(x.c)m.push(esc(T.closed));r.h='<b>'+esc(x.a||T.layers[0])+'</b><br>'+m.join(' &middot; ')+go(r);p.setContent(r.h);\n"
   +"}).catch(function(){p.setContent(esc(T.offline)+go(r));});}\n"
   +"D.forEach(function(r){var k=r[0],h='<b>'+esc(r[4]||T.layers[k])+'</b>',meta=[];\n"
   +" if(r[3])meta.push(esc(r[3]));if(r[5])meta.push(esc(r[5]));if(k==0&&r[6])meta.push(esc(T.access));\n"
   +" if(k==1){var a=[];T.am.forEach(function(n,i){if(r[7]&(1<<i))a.push(n);});if(a.length)meta.push(esc(a.join(', ')));}\n"
   +" if(meta.length)h+='<br>'+meta.join(' &middot; ');\n"
   +" h+='<br><a href=\"https://www.google.com/maps/dir/?api=1&amp;travelmode=walking&amp;destination='+r[1]+','+r[2]+'\">'+esc(T.route)+' &#8599;</a>';\n"
   +" L.circleMarker([r[1],r[2]],{radius:k==0?5:6,color:DARK?'#000':'#fff',weight:1,fillColor:col[k],fillOpacity:0.9}).bindPopup(r[8]?esc(T.wait):h).on('popupopen',function(e){if(r[8])full(e.popup,r);}).addTo(groups[k]);});\n"
   +"var o={};groups.forEach(function(g,i){g.addTo(map);o['<span class=\"dot\" style=\"background:'+col[i]+'\"></span>'+esc(T.layers[i])]=g;});\n"
   +(kyiv?"L.control.layers(null,o,{collapsed:true}).addTo(map);\n":"")
   +"if(C){map.setView(C,15);L.circleMarker(C,{radius:8,color:'#fff',weight:3,fillColor:'#e5484d',fillOpacity:1}).bindTooltip(esc(T.you),{permanent:true,direction:'top'}).addTo(map);}\n"
   +"else map.setView("+view+");\n"
   +"</script></body></html>";
 }
}
