import java.io.File;
import java.util.Arrays;
import java.util.Scanner;
public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        String currDirPath = System.getProperty("user.dir") ;
        String path = System.getenv("PATH");
        String[] pathDirs = path.split(":");

        while (true) {
            System.out.print("$ ");
            String input = sc.nextLine();

            String[] words = input.split(" ") ;
            String command = words[0] ;
            String[] rest = Arrays.copyOfRange(words , 1 , words.length) ;
            String result = String.join(" " , rest) ;

            if(command.equals("pwd")){        
                System.out.println(currDirPath) ;
            }else if (command.equals("exit")) {
                break;
            } else if (command.equals("echo")) {
                System.out.println(result);
            }else if (command.equals("cd")) {
                File f = new File(result) ;
                if(f.isDirectory() && f.isAbsolute()){
                    currDirPath = f.getAbsolutePath() ;
                }else{
                    System.out.println("cd: " + result + ": No such file or directory");
                }
            } else if (command.equals("type")) {
                System.out.println(type(result));
            } else {
                if(getExecutable(command) != null){
                    Process process = Runtime.getRuntime().exec(input.split(" ")) ;
                    process.getInputStream().transferTo(System.out) ;
                }else{
                    System.out.println(command + ": command not found");
                }
            }
        }

        sc.close();
    }

    public static String type(String command) {
        String[] commands = {"exit", "echo", "type" , "pwd" , "cd"};
        String path = System.getenv("PATH");
        String[] pathDirs = path.split(":");

        for (int i = 0; i < commands.length; i++) {
            if (commands[i].equals(command)) {
                return command + " is a shell builtin";
            }
        }

        for (int i = 0; i < pathDirs.length; i++) {
            File file = new File(pathDirs[i], command);
            if (file.exists() && file.canExecute()) {
                return command + " is " + file.getAbsolutePath();
            }
        }

        return command + ": not found";
    }

    public static String getExecutable(String command){
        String path = System.getenv("PATH") ;
        String[] pathDirs = path.split(":") ;

        for(int i=0 ; i<pathDirs.length ; i++){
            File file = new File(pathDirs[i] , command) ;

            if(file.exists() && file.canExecute()){
                return file.getAbsolutePath() ;
            }
        }

        return null ;
    }
}
