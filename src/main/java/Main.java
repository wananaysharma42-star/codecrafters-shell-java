import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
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

            List<String> words = parse(input) ;

            if(words.isEmpty()){
                continue ;
            }

            String stdoutFile = null ;
            String stderrFile = null ;

            List<String> commandWords = new ArrayList<>() ;

            for(int i = 0; i < words.size(); i++){
                if(words.get(i).equals(">") ||
                   words.get(i).equals("1>")){
                    stdoutFile = words.get(i + 1);
                    i++;
                }
                else if(words.get(i).equals("2>")){
                    stderrFile = words.get(i + 1);
                    i++;
                }
                else{
                    commandWords.add(words.get(i));
                }
            }

            String command = commandWords.get(0) ;
            String result = "" ;

            if(commandWords.size() > 1){
                result = String.join(" " , commandWords.subList(1, commandWords.size())) ;
            }

            if(command.equals("pwd")){        
                String output = currDirPath.toString() + "\n";

                if(stdoutFile != null){
                    Files.writeString(Paths.get(stdoutFile), output);
                }else{
                    System.out.print(output);
                }

                if(stderrFile != null){
                    Files.writeString(Paths.get(stderrFile), "") ;
                }
            }else if (command.equals("exit")) {
                break;
            } else if (command.equals("echo")) {
                if(stdoutFile != null){
                    Files.writeString(Paths.get(stdoutFile), result + "\n") ;
                }else{
                    System.out.println(result);
                }

                if(stderrFile != null){
                    Files.writeString(Paths.get(stderrFile), "") ;
                }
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
                String output = type(result) + "\n";

                if(stdoutFile != null){
                    Files.writeString(Paths.get(stdoutFile), output);
                }else{
                    System.out.print(output);
                }

                if(stderrFile != null){
                    Files.writeString(Paths.get(stderrFile), "") ;
                }
            } else {
                if(getExecutable(command) != null){
                    ProcessBuilder pb = new ProcessBuilder(commandWords) ;
                    pb.directory(currDirPath.toFile()) ;
                    
                    if(stdoutFile != null){
                        pb.redirectOutput(new File(stdoutFile));
                    }

                    if(stderrFile != null){
                        pb.redirectError(new File(stderrFile)) ;
                    }
                    Process process = pb.start();
                    if(stdoutFile == null){
                        process.getInputStream().transferTo(System.out);
                    }
                    if(stderrFile == null){
                        process.getErrorStream().transferTo(System.err);
                    }
                    process.waitFor();
                }else{
                    System.out.println(command + ": command not found");
                }
            }
        }

        sc.close();
    }

    public static List<String> parse(String input){
        List<String> args = new ArrayList<>() ;
        StringBuilder current = new StringBuilder() ;

        boolean inSingleQuotes = false ;
        boolean inDoubleQuotes = false ;
        boolean escaped = false ;

        for(int i=0 ; i<input.length() ; i++){
            char ch = input.charAt(i) ;

            if (escaped) {
                current.append(ch);
                escaped = false;
                continue;
            }

            if(!inSingleQuotes && !inDoubleQuotes && ch == '\\'){
                escaped = true ;
            }else if(inDoubleQuotes && ch == '\\'){
                if(i+1 < input.length()){
                    char next = input.charAt(i+1) ;

                    if(next == '"' || next == '\\'){
                        current.append(next) ;
                        i++ ;
                    }else{
                        current.append('\\') ;
                    }
                }else{
                    current.append('\\') ;
                }
            }else if(ch == '\'' && !inDoubleQuotes){
                inSingleQuotes = !inSingleQuotes ;
            }else if(ch == '"' && !inSingleQuotes){
                inDoubleQuotes = !inDoubleQuotes ;
            }else if(Character.isWhitespace(ch) && !inSingleQuotes && !inDoubleQuotes){
                if(current.length() > 0){
                    args.add(current.toString()) ;
                    current.setLength(0);
                }
            }else{
                current.append(ch) ;
            }
        }

        if(current.length() > 0){
            args.add(current.toString()) ;
        }

        return args ;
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
