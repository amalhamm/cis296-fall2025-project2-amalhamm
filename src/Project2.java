import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.io.*;
import java.util.Random;
import java.io.Serializable;


//player class
    class Player implements Serializable {
        String name;
        int money; //current balance
        int position; // index on board(0=GO)
        boolean stuckInJail = false; //stay in jail if doesnt have $50

        Player(String name, int money) {
            this.name = name;
            this.money = money;
            this.position = 0; //start which is GO
        }
    }

    //property class
    class Property implements Serializable {
        String name;
        int purchasePrice; //buy if not owned
        int rent;//rent if owned
        boolean isJailCell;
        Player owner; // null if unowned

        Property(String name, int purchasePrice, int rent) {
            this.name = name;
            this.purchasePrice = purchasePrice;
            this.rent = rent;
            this.owner = null;
            this.isJailCell = false;
        }
    }

//board class
    class Board implements Serializable {
        List<Property> properties; // List of properties on the board

        Board() {
            properties = new ArrayList<>();
            // Initialize essential board properties (demo)

            properties.add(new Property("GO", 0, 0));
            properties.add(new Property("Mediterranean Ave", 60, 2));
            properties.add(new Property("Baltic Ave", 60, 4));
            properties.add(new Property("Oriental Ave", 100, 6));
            properties.add(new Property("Vermont Ave", 100, 6));
            properties.add(new Property("Jail Cell", 0, 0));
            properties.add(new Property("Connecticut Ave", 120, 8));
            properties.add(new Property("St. Charles Place", 140, 10));
            properties.add(new Property("States Ave", 140, 10));
            properties.add(new Property("Virginia Ave", 160, 12));
            properties.add(new Property("Go to Jail", 0, 0));
        }

        int size() {     // Returns the total number of properties on the board
            return properties.size();
        }
        // Returns the property at a specific board position
        Property getPropertyAt(int pos) {
            return properties.get(pos);
        }
    }
    //main class
public class Project2 {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Random rand = new Random();//for dice rolls
        //create board:
        Board board;
        List<Player> players;
        int current = 0; // Index of current player in the declared list

        File saveFile = new File("monopoly_save.dat");
        //to load a saved game
        if (saveFile.exists()) {
            //If file corrupted...
            try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(saveFile))) {
                board = (Board) in.readObject();
                players = (List<Player>) in.readObject();
                System.out.println("Game loaded!");
            } catch (Exception e) {
                //start new game if failed to load
                System.out.println("Failed to load. Starting new game.");
                board = new Board();
                players = setupPlayers(sc);
            }
        } else {
            //start a new game if file doesnt exist
            board = new Board();
            players = setupPlayers(sc);
        }
        int doublesCount = 0;//to check doubles in arow
        //game loop
        while (players.size() > 1) {
            Player player = players.get(current);
            //to show whos turn it is
            System.out.println("\n--- " + player.name + "'s turn --- $" + player.money);
            System.out.println("Press Enter to roll dice, 's' to save and continue, 'q' to save & quit.");
            String option = sc.nextLine().trim();//to take out spaces

            if (option.equalsIgnoreCase("s")) {
                saveGame(board, players);
                continue;//continue to run after saving
            }
            if (option.equalsIgnoreCase("q")) {
                saveGame(board, players);
                break;//exit game
            }

            boolean turnEnds = false;
            //player roll loop, handles doubles
            while (!turnEnds) {
                //roll both dice
                int die1 = rand.nextInt(6) + 1;
                int die2 = rand.nextInt(6) + 1;
                int total = die1 + die2;
                System.out.println(player.name + " rolled " + die1 + " + " + die2 + " = " + total);

                //Jail check
                if (player.stuckInJail) {
                    if(player.money >= 50) {
                        player.money -= 50;//pay $50 to leave jail
                        System.out.println("Paid to get out of jail.");
                        player.stuckInJail  = false;//leave jail
                    }
                    else{
                        System.out.println("Not enough money! Skipping until next turn");
                        turnEnds = true; // Skip turn
                        break;
                    }
                }

                //handling doubles,  following the rule
                if (die1 == die2) {
                    doublesCount++;
                    //if 3 doubles in a row, go to jail
                    if (doublesCount == 3) {
                        System.out.println("Three doubles! Go to jail, pay $50.");
                        if(player.money >= 50) {
                            player.money -= 50;
                            System.out.println("Paid to get out of jail.");
                        }
                        else{
                            System.out.println("Not enough money! Skipping until next turn");
                            player.stuckInJail  = true;
                        }

                        player.position = 5; // move to Jail
                        doublesCount = 0;
                        turnEnds = true;
                        break;
                    }
                } else {
                    doublesCount = 0; //reset doubles count
                }

                // move player
                int oldPos = player.position;
                player.position = (player.position + total) % board.size();
                //Collect $200 if passed GO
                if (player.position < oldPos) {
                    player.money += 200;
                    System.out.println("Passed GO! +$200");
                }
                Property landed = board.getPropertyAt(player.position);
                System.out.println("Landed on " + landed.name);

                // landed on go to jail
                if (landed.name.equals("Go to Jail")){
                    player.stuckInJail = true;
                    player.position = 5;
                }
                else if (landed.name.equals("Jail Cell") || landed.name.equals("GO")){
                    System.out.println("Cannot do anything!");
                }
                // property rules
                else {
                    //allow  player to buy property if unowned
                    if (landed.owner == null) {
                        System.out.print("Buy for $" + landed.purchasePrice + "? (y/n): ");
                        if (sc.nextLine().equalsIgnoreCase("y") && player.money >= landed.purchasePrice) {
                            player.money -= landed.purchasePrice;//paying
                            landed.owner = player;
                            System.out.println(player.name + " bought " + landed.name);
                        }
                    //allow player to rent property if owned
                    } else if (landed.owner != player) {
                        System.out.println("Pay rent $" + landed.rent + " to " + landed.owner.name);
                        player.money -= landed.rent;//paying
                        landed.owner.money += landed.rent;

                        //check If a player runs out of money, put all their property back to unowned
                        if (player.money <= 0) {
                            System.out.println(player.name + " is bankrupt!");
                            for (Property p : board.properties)
                                if (p.owner == player)
                                    p.owner = null;//reset properties
                            players.remove(player);
                            turnEnds = true;
                            if (players.size() == 1) {
                                System.out.println(players.get(0).name + " wins!");
                                break;
                            }
                        }
                    }
                }
                if (die1 != die2)
                    turnEnds = true; // end turn unless doubles
            }

            if (players.size() <= 1) break;
            //move to next player
            current = (current + 1) % players.size();
        }
        sc.close();//close scanner
    }
    // SETUP PLAYERS
    private static List<Player> setupPlayers(Scanner sc) {
        List<Player> players = new ArrayList<>();
        System.out.print("Number of players: ");
        int n = Integer.parseInt(sc.nextLine());
        //create players with initial amount of money
        for (int i = 1; i <= n; i++) {
            System.out.print("What is the name of player " + i + ": ");
            players.add(new Player(sc.nextLine(), 1500));
        }
        return players;
    }

    // SAVE GAME
    private static void saveGame(Board board, List<Player> players) {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream("monopoly_save.dat"))) {
            out.writeObject(board);//save board changes
            out.writeObject(players);//save payer status
            System.out.println("Game saved!");
        } catch (IOException e) {
            System.out.println("Failed to save game.");
        }
    }
}

