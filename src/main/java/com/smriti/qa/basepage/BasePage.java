package com.smriti.qa.basepage;

import java.io.FileInputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.Properties;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.edge.EdgeDriver;

import com.smriti.qa.util.TestUtil;

public class BasePage {
	
	public static WebDriver driver;
	public static Properties prop;
	
	public BasePage() {
		String path = System.getProperty("user.dir")
	            + "/src/main/java/com/smriti/qa/confiq/config.properties";
	    try (FileInputStream ip = new FileInputStream(path)) {
	        prop = new Properties();
	        prop.load(ip);
	    } catch (IOException e) {
	        throw new RuntimeException("Config file could not be read: " + path, e);
	    }
	}
	
	public static void initialization() {
		String browserName = prop.getProperty("browser").trim();
		if(browserName.equals("chrome")) {
			driver = new ChromeDriver();
		}
		else {
			driver = new EdgeDriver();
		}
		
		driver.manage().deleteAllCookies();
		driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(TestUtil.IMPLICIT_WAIT));
		driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(TestUtil.PAGE_LOAD_TIMEOUT));
		driver.manage().window().maximize();
		
		driver.get(prop.getProperty("url"));
		
	}
	
	
}
