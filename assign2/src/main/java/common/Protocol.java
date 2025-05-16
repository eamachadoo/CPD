package common;

public class Protocol {
    // Commands
    public static final String AUTH = "AUTH";
    public static final String REGISTER = "REGISTER";
    public static final String LOGOUT = "LOGOUT";
    
    // Responses
    public static final String AUTH_SUCCESS = "AUTH_SUCCESS";
    public static final String AUTH_FAILED = "AUTH_FAILED";
    public static final String REGISTER_SUCCESS = "REGISTER_SUCCESS";
    public static final String REGISTER_FAILED = "REGISTER_FAILED";
    public static final String LOGOUT_SUCCESS = "LOGOUT_SUCCESS";
    
    // Room commands
    public static final String CREATE_ROOM = "CREATE_ROOM";
    public static final String JOIN_ROOM = "JOIN_ROOM";
    public static final String LEAVE_ROOM = "LEAVE_ROOM";
    public static final String LIST_ROOMS = "LIST_ROOMS";
    public static final String SEND_MSG = "SEND_MSG";
    public static final String WHEREAMI = "WHEREAMI";
    public static final String CURRENT_ROOM = "CURRENT_ROOM";
    public static final String DELETE_ROOM = "DELETE_ROOM";
    
    // Room responses
    public static final String ROOM_CREATED = "ROOM_CREATED";
    public static final String ROOM_JOINED = "ROOM_JOINED";
    public static final String ROOM_LEFT = "ROOM_LEFT";
    public static final String NEW_MESSAGE = "NEW_MESSAGE";
    public static final String ERROR_NOT_IN_ROOM = "ERROR_NOT_IN_ROOM";
    public static final String ROOM_LIST = "ROOM_LIST";
    public static final String ROOM_DELETED = "ROOM_DELETED";
    public static final String ERROR_NOT_OWNER = "ERROR_NOT_OWNER";
    
    // Formatting
    public static final String DELIMITER = " ";
    public static final String MSG_FORMAT = "[%s][%s] %s: %s"; // [room][timestamp] user: message

    // AI 
    public static final String CREATE_AI_ROOM = "CREATE_AI_ROOM";
    public static final String BOT_MESSAGE = "BOT_MSG";
    public static final String AI_ERROR = "AI_ERROR";

    // Fault Tolerance
    public static final String RECONNECT = "RECONNECT";
    public static final String RECONNECT_SUCCESS = "RECONNECT_SUCCESS";
    public static final String RECONNECT_FAILED = "RECONNECT_FAILED";
    public static final String TOKEN_EXPIRED = "TOKEN_EXPIRED";
}