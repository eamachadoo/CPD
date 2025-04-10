package common;

public class Protocol {
    // Commands
    public static final String AUTH = "AUTH";
    public static final String REGISTER = "REGISTER";
    
    // Responses
    public static final String AUTH_SUCCESS = "AUTH_SUCCESS";
    public static final String AUTH_FAILED = "AUTH_FAILED";
    public static final String REGISTER_SUCCESS = "REGISTER_SUCCESS";
    public static final String REGISTER_FAILED = "REGISTER_FAILED";
    
    // Formatting
    public static final String DELIMITER = " ";
    public static final String CMD_FORMAT = "%s %s %s";
}