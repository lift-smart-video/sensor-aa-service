// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @purpose Thrift Device Discovery Server Prototype
 
*/

package sensoraas_api.db;

import java.lang.String;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import fr.dudie.nominatim.client.request.*;
import fr.dudie.nominatim.client.request.paramhelper.PolygonFormat;
import fr.dudie.nominatim.model.*;
import fr.dudie.nominatim.client.*;

import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;

import java.sql.*;
import org.postgresql.util.PGobject;

import fence.util.ConfigurationData;
import sensoraas_api.api.*;

public class DeviceGeoLocationDetails {
  ConfigurationData confData = null;
  /* static */ JsonNominatimClient nominatimClient;
  DevicePool Pool = null;

  public DeviceGeoLocationDetails(ConfigurationData conf, DevicePool pool) {
    confData = conf;
    Pool = pool;
  }
  
  public void addDeviceToLocationDB(String deviceUID, DeviceLocation dev_location) {
	GeoPoint gp = dev_location.getValue().getBoundary().getGeo_point().get(0);
	String point = "'SRID=4326;POINT(" + gp.latitude + " " + gp.longtitude +")'";
	String update = "INSERT INTO devicelocation (uid, location) VALUES ('"
		  		+ deviceUID
		  		+ "', "
		  		+ point
		  		+ ")";
	
	if (Pool.connect()) {
      try(Statement s = Pool.conn.dbc.createStatement()) {
		s.executeUpdate(update);
	  } catch (SQLException e) {
		// TODO Auto-generated catch block
		e.printStackTrace();
	  }
	} 
  }

  public void setNominatimClient() {	
	if(nominatimClient == null) {
	  CloseableHttpClient client = HttpClients.createDefault();
	  nominatimClient = new JsonNominatimClient(client, "");
	}
  }
  
  Set<String> getSetFromDatabase(String query) {
	Set<String> res = new HashSet<String>();
	
	if (Pool.connect()) {
	  try {
	    ((org.postgresql.PGConnection)Pool.conn).addDataType("geometry",(Class<? extends PGobject>) Class.forName("org.postgis.PGgeometry"));
	    ((org.postgresql.PGConnection)Pool.conn).addDataType("box2d",(Class<? extends PGobject>) Class.forName("org.postgis.PGbox2d"));

	    try (/* query = "SELECT uid, locationdescription from device_location"; */
	         Statement s = Pool.conn.dbc.createStatement();
	         ResultSet r = s.executeQuery(query)) {
	      while(r.next()) {
	        String uid = r.getString(1);
	        System.out.print(uid);
	        res.add(uid);
	      }
	    } catch (Exception ex) {
          res = null;
          ex.printStackTrace();
	    }
	  } catch (Exception eex) {
        res = null;
        eex.printStackTrace();
	  }
	}
	return res;
}
  
  /*
   * Unfortunately, the Geocoder API returns a Polygon where long comes before lat for each coordinate
   * The format should be lat,long in order for the query to work in PostGIS
   * This function switches the order for each coordinate to make it the correct format for PostGIS queries
   * The bigger the polygon, the slower this will be
   */
  String getCorrectPolygonFormat(String input) {
	  String polygon = "'SRID=4326;POLYGON((";
	  input = input.substring(9, input.length() - 2);
	  System.out.println(input);
	  String[] splitArr = input.split(",");
	  int index = 0;
	  for(String pair : splitArr) {
		  String[] coordinates = pair.split(" ");
		  String lat = coordinates[1];
		  String lon = coordinates[0];
		  polygon = polygon + lat + " " + lon;
		  
		  if(index < splitArr.length-1) {
			  polygon += ", ";
		  }
		  index++;		  
	  }  
	  polygon += "))'";
	  System.out.println(polygon);
	  return polygon;
  }

  public Set<String>  getLocationCandidateFilter(DeviceLocation in_location) {
  /* note: return null if no filter (no loc value, return empty map if nothing found, other the filter map */
    Set<String> res = null;
    LocType type = in_location.getType();
    if (in_location != null && (type != LocType.NONE && type != null)) {
      res = new HashSet<>();
      /* Fill the Map from GeoSpatial Query */    
      LocationValue locationVal = in_location.getValue();
      String query = "";
      //if polygon or point is already defined, no need to geocode address
      //assumption is that the polygon is closed (beginning and end coordinate are the same)
      
      if(type == LocType.POLYGON) {
    	  //type is polygon but area isn't set..
    	  if(!locationVal.isSetBoundary()) {
    		  return null;
    	  }
    	  
    	  //could make this section of the code more concise
    	  // Area area = locationVal.getArea();
    	  //if it is a single point single point  	  
    	  if (locationVal.getBoundary().getGeo_point().size() == 1) {
    		  GeoPoint p = locationVal.getBoundary().getGeo_point().get(0);
    		  
    		  String lat = Double.toString(p.getLatitude());
    		  String lon = Double.toString(p.getLongtitude());
    		  
    		  String point = "'SRID=4326;POINT(" + lat + " " + lon +")'";	  
    		  query = "SELECT uid from device_location WHERE ST_Contains(ST_GeomFromText("
  	    			+ point
  	    			+")::geometry, device_location.location::geometry)";  				     		  
    	  }
    	  //is a polygon (multiple points)
    	  else if(locationVal.getBoundary().getGeo_point().size() > 1) {
    		  
    		  List<GeoPoint> points = locationVal.getBoundary().getGeo_point();
    		  String polygon = "'SRID=4326;POLYGON((";
    		  int index = 0;
    		  for(GeoPoint p : points) {
    			  String lat = Double.toString(p.getLatitude());
        		  String lon = Double.toString(p.getLongtitude());
        		  polygon = polygon + lat + " " + lon;
        		  
        		  if(index < points.size()-1) {
        			  polygon += ", ";
        		  }
        		  index++;       		  
    		  }
    		  polygon += "))'";
    		  
    		  query = "SELECT uid from devicelocation WHERE ST_Contains(ST_GeomFromText("
    	    			+ polygon
      	    			+")::geometry, devicelocation.location::geometry)";  	
    	  }
    	  //location hasn't been converted to a point or polygon and needs to be converted for the query   	    		  
      }  else {
    	  
		  setNominatimClient();
		  
		  NominatimSearchRequest req = new NominatimSearchRequest();
		  NominatimReverseRequest r = new NominatimReverseRequest();
			
		  ExtendedSearchQuery ext = new ExtendedSearchQuery();
		  //ALL OF THIS IS BASED ON WHAT I UNDERSTOOD FROM THE THRIFT FILE
		  //List<String> loc = in_location.getValue().getLocation().getLines();
		  if(type == LocType.GEOPOLITICAL) {
			  LocationGeoPolitical geoPolLoc = locationVal.getGeopolitical_boundary();
			  // String[] addressArr = address.split(",");
			  //
			  // for now assumed have: city/suburb, state, country
			  //
			  int idx = geoPolLoc.lines.size() - 1;
			  if (idx >= 0) {
			    ext.setCountry(geoPolLoc.lines.get(idx));
			    idx--;
			  }
			  if (idx >= 0) {
			    ext.setState(geoPolLoc.lines.get(idx));
			    idx--;
			  }
			  if (idx >= 0) {
			    ext.setCity(geoPolLoc.lines.get(idx));
			  }
			  
		  }
		  else if (type == LocType.POSTAL) {
			LocationPostal postal = locationVal.getPostal_area();
			ext.setPostalCode(postal.code);
			ext.setCountry(postal.jurisdiction);			  
		  }
		  else if (type == LocType.ADDRESS) {
			  List<String> loc = locationVal.getAddress().getLines();
			  //is each element of this list a different street address? clarify with john
			  // String[] addressArr = loc.get(0).split(",");
			  ext.setStreet(loc.get(0));
			  ext.setCity(loc.get(1));
			  ext.setState(loc.get(2));
		  }
		  
		 req.setQuery(ext);
		 req.setPolygonFormat(PolygonFormat.TEXT);
		 try {
			 
			List<Address> addresses = nominatimClient.search(req);
			Address address = addresses.get(0);
			//index 0 has all of the info (lat/long, polygon boundaries if its an area)
			if(address.getWkt() != null) {
				
				String polygon = getCorrectPolygonFormat(address.getWkt());					
				query = "SELECT uid from device_location WHERE ST_Contains(ST_GeomFromText("
    	    			+ polygon
      	    			+")::geometry, device_location.location::geometry)"; 
				System.out.println(query);
			}
			else {//specific address, only lat/long coordinates
				String lat = Double.toString(address.getLatitude());
	    		String lon = Double.toString(address.getLongitude());
	    		  
	    		String point = "'SRID=4326;POINT(" + lat + " " + lon +")'";	  
	    		query = "SELECT uid from devicelocation WHERE ST_Contains(ST_GeomFromText("
	  	    			+ point
	  	    			+")::geometry, devicelocation.location::geometry)";  		
				
			}
			
			
			
		} catch (IOException e) {
			e.printStackTrace();
		}	 
		  
	  }
	  res = getSetFromDatabase(query);
      
    }
    return res;
  }
}
