// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

import java.sql.*;
import java.util.*;
import java.lang.*;
import org.postgis.*;
import java.lang.Object;
import org.postgresql.util.PGobject;
import org.postgresql.geometric.PGpolygon;
public class TestPostGIS {

	public static void main(String[] args) {
		// TODO Auto-generated method stub
		java.sql.Connection conn;
		
		System.out.println();
		try {
			Class.forName("org.postgresql.Driver");
			String url = "jdbc:postgresql://10.97.119.81:5432/lab-discovery-db";
			Properties props = new Properties();
			props.setProperty("user", "nidhi");
			props.setProperty("password", "dubagunta");
			conn = DriverManager.getConnection(url, props);
			
			((org.postgresql.PGConnection)conn).addDataType("geometry",(Class<? extends PGobject>) Class.forName("org.postgis.PGgeometry"));
		    ((org.postgresql.PGConnection)conn).addDataType("box2d",(Class<? extends PGobject>) Class.forName("org.postgis.PGbox2d"));
		    //((org.postgresql.PGConnection)conn).addDataType("polygon",(Class<? extends PGobject>) Class.forName("org.postgis.PGpolygon"));
		    
		    
		    Statement s = conn.createStatement();	

		    //s.executeUpdate("INSERT INTO gen_geom (customer, location) VALUES ('Race Trac', 'SRID=4326;POINT(33.130633312857405 -96.81570768250963)')");
		    ResultSet r = s.executeQuery("select uid,customer,location from geom_points");
		    System.out.println("Rows in geom_points");
		    while(r.next()) {
		    	
		    	int uid = r.getInt(1);
		    	String customer = r.getString(2);
		    	PGgeometry geom = (PGgeometry)r.getObject(3);
		    	System.out.print("Device " + uid + ": ");
		    	System.out.print(customer + ", ");
		    	System.out.println(geom.getValue());
		    	//PGgeography g = new PGgeography();
	

		    }
	    	String polygon = "'SRID=4326;POLYGON((33.092163932981194 -96.84386216149665, "
	    			+ "33.09388971722558 -96.78875885866373, "
	    			+ "33.05922372609067 -96.79030381104856,"
	    			+ "33.062244957374745 -96.84437714560423,"
	    			+ "33.092163932981194 -96.84386216149665))'"; 
	    	
//	    	String polygon2 = "'SRID=4326;POLYGON((33.07494562016981 -96.83419280744454, "
//	    			+ "33.074514084337565 -96.82148986535843, "
//	    			+ "33.069335489249276 -96.82131820397889,"
//	    			+ "33.06717765134041 -96.83436446882408,"	    			
//	    			+ "33.07494562016981 -96.83419280744454))'"; 
//	    	System.out.println("try to insert into gen_geom");
//	    	
//		    String gen_geomQuery = "INSERT INTO gen_geom (customer, location) VALUES ('example_polygon', "
//		    		+ "ST_GeomFromText("
//		    		+ polygon2
//		    		+ "))";
//		    s.executeUpdate(gen_geomQuery);
	    	
	    	String query = "SELECT uid,customer,location from geom_points WHERE ST_Contains(ST_GeomFromText("
	    			+ polygon
	    			+")::geometry, geom_points.location::geometry)";
	    	
	    	//System.out.println(query);
	    	
	    	PGgeometry[] geoms = new PGgeometry[2];
	    	
	    	r = s.executeQuery(query);
	    	System.out.println();
	    	System.out.println("Devices from geom_points within polygon");
	    	int index = 0;
		    while(r.next()) {
		    	
		    	int uid = r.getInt(1);
		    	String customer = r.getString(2);
		    	System.out.print("Device " + uid + ": ");
		    	System.out.print(customer + ", ");
		    	System.out.println();
		    	geoms[index] = (PGgeometry)r.getObject(3);
		    	index++;

		    }
		    
		    //Calculate distance between two points on spherical plane
		    String distanceQuery = "SELECT ST_DistanceSphere ('"
		    		+ geoms[0].toString()
		    		+ "'::geometry, '"
		    		+ geoms[1].toString()
		    		+ "'::geometry)";
		    
	    	System.out.println();
	    	System.out.println("Distance between 7/11 and HQ");
		    //System.out.println(distanceQuery);
		    r = s.executeQuery(distanceQuery);
		    r.next();
		    System.out.print(r.getDouble(1));
	    	System.out.println(" meters");
		 

		   
	       System.out.println();
		   System.out.println("Rows in gen_geom");
		   r = s.executeQuery("select uid,customer,location from gen_geom");
		    
		   while(r.next()) {
			   int uid = r.getInt(1);
			   String customer = r.getString(2);
			   PGgeometry geom = (PGgeometry)r.getObject(3);
			   System.out.print("Place " + uid + ": ");
			   System.out.print(customer + ", ");
			   System.out.println(geom.getValue());
		    	//PGgeography g = new PGgeography();
	

		    }
		   
		   
		    query = "SELECT uid,customer,location from gen_geom WHERE ST_Contains(ST_GeomFromText("
	    			+ polygon
	    			+")::geometry, gen_geom.location::geometry)";
		   
		    
	    	r = s.executeQuery(query);
	    	System.out.println();
	    	System.out.println("Places in gen_geom within polygon");
		    while(r.next()) {
		    	
		    	int uid = r.getInt(1);
		    	String customer = r.getString(2);
		    	System.out.print("Device " + uid + ": ");
		    	System.out.print(customer + ", ");
		    	System.out.println();

		    }
		   
		   s.close();
		   conn.close();
			
		}
		catch(Exception e) {
			System.out.println(e);
		}
		

	}

}
