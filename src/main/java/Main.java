import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Scanner;
public class Main {
    static Path currDirPath = Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize() ;
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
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
                System.out.println(currDirPath.toString()) ;
            }else if (command.equals("exit")) {
                break;
            } else if (command.equals("echo")) {
                System.out.println(result);
            }else if (command.equals("cd")) {
                String target ;
                if(result.length() > 1){
                    target = result ;
                }else{
                    target = System.getenv("HOME") ;
                }

                if(target == null){
                    target = System.getProperty("user.home") ;
                }

                if(target.equals("~")){
                    target = System.getProperty("user.home") ;
                }

                Path newDirPath = currDirPath.resolve(target).normalize() ;

                if(Files.isDirectory(newDirPath)){
                    currDirPath = newDirPath ;
                }else{
                    System.out.println("cd: " + target + ": No such file or directory");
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
