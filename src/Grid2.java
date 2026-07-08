//adapted from:
//Copyright M.M.Kuttel 2024 CSC2002S, UCT
//By Ruth-ann Rudolph - RDLRUT001
//09/08/2024

package serialAbelianSandpile;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;
import javax.imageio.ImageIO;

public class Grid2 {
    private int rows, columns;
    private int[][] grid; 
    private int[][] updateGrid;
    private int[][] temp; //will be used to speed up the grid and update grid transisting during the next time step method
    int threshold = Runtime.getRuntime().availableProcessors() - 1; //used to determine sequential cut-off

    public Grid2(int w, int h) {
        rows = w + 2; //creates the "sink" border
        columns = h + 2; //creates the "sink" border
        grid = new int[this.rows][this.columns];
        updateGrid = new int[this.rows][this.columns];
        threshold = rows/threshold; //calculates the cut-off point 
        //sets all the values in the grid to zero
        for(int i = 0; i < this.rows; i++) {
            for(int j = 0; j < this.columns; j++) {
                grid[i][j] = 0;
                updateGrid[i][j] = 0;
            }
        }
    }

    public Grid2(int[][] newGrid) {
        this(newGrid.length, newGrid[0].length); //calls the constructor above
        threshold = rows/threshold; //calculates the cut-off point 
        //sets all the values in the grid to what was in the newGrid
        for(int i = 1; i < rows - 1; i++) {
            for(int j = 1; j < columns - 1; j++) {
                this.grid[i][j] = newGrid[i - 1][j - 1];
            }
        }
    }

    public Grid2(Grid2 copyGrid) {
        this(copyGrid.rows - 2, copyGrid.columns - 2); //calls the constructor above
        threshold = rows/threshold; //calculates the cut-off point 
        //sets all the values in the grid to what was in the copyGrid
        for(int i = 0; i < rows; i++) {
            for(int j = 0; j < columns; j++) {
                this.grid[i][j] = copyGrid.get(i, j);
            }
        }
    }

    public int getRows() {
        return rows - 2; //remove sink border
    }

    public int getColumns() {
        return columns - 2; //remove sink border
    }

    int get(int i, int j) {
        return this.grid[i][j]; //return the value of the single grid point
    }

    void setAll(int value) { //set all values in the grid to the given value
        for(int i = 1; i < rows - 1; i++) {
            for(int j = 1; j < columns - 1; j++) {
                grid[i][j] = value;
            }
        }
    }

    public void nextTimeStep() { //moves the grid to the next time step
        temp = grid; //temp holds the current grid values
        grid = updateGrid; //sets grid to the values of the new, updated grid
        updateGrid = temp; //sets update grid to the values of the origanal grid
    }

    public boolean update() {
        ForkJoinPool pool = ForkJoinPool.commonPool(); //creates the thread pool
        boolean hasChanged = pool.invoke(new UpdateTask(1, rows - 1));//invokes the thread pool and update task class
        if (hasChanged) { //if there was a change in the grid
            nextTimeStep(); 
        }
        return hasChanged;
    }

    //inner class to update the grid during each time step
    private class UpdateTask extends RecursiveTask<Boolean> {
        private final int startRow, endRow;
    
        public UpdateTask(int startRow, int endRow) { //constructor
            this.startRow = startRow;
            this.endRow = endRow;
        }
    
        @Override
        protected Boolean compute() {  //returns a boolean to indicate if a change has occured
            if ((endRow - startRow) <= threshold) {
                // Process the grid segment sequentially
                boolean change=false;
		        //do not update border; start at startRow - end at endRow and update the grid in that range
		        for( int i = startRow; i<endRow; i++ ) {
			        for( int j = 1; j<columns-1; j++ ) {
				        updateGrid[i][j] = (grid[i][j] % 4) + 
					        	(grid[i-1][j] / 4) +
					        	grid[i+1][j] / 4 +
					        	grid[i][j-1] / 4 + 
					        	grid[i][j+1] / 4;
				        if (grid[i][j]!=updateGrid[i][j]) {  
				        	change=true; //indicates if a change occured in the given rows
				        }
		}} //end nested forloop
                return change;
            } else {
                // Split the task into two subtasks
                int midRow = (startRow + endRow) / 2;
    
                UpdateTask topTask = new UpdateTask(startRow, midRow);
                UpdateTask bottomTask = new UpdateTask(midRow, endRow);
    
                topTask.fork(); // Fork top task in a different thread
                boolean bottomResult = bottomTask.compute(); // Compute bottom task in the current task
                boolean topResult = topTask.join(); // Join top task to ensure that section is complete
    
                return topResult || bottomResult; //if either is true - return true as a change has occured
            }
        }
    }

    //display the grid in text format
    void printGrid() {
        int i, j;
        //border is not printed
        System.out.printf("Grid:\n");
        System.out.printf("+");
        for(j = 1; j < columns - 1; j++) System.out.printf("  --");
        System.out.printf("+\n");
        for(i = 1; i < rows - 1; i++) {
            System.out.printf("|");
            for(j = 1; j < columns - 1; j++) {
                if (grid[i][j] > 0) 
                    System.out.printf("%4d", grid[i][j]);
                else
                    System.out.printf("    ");
            }
            System.out.printf("|\n");
        }
        System.out.printf("+");
        for(j = 1; j < columns - 1; j++) System.out.printf("  --");
        System.out.printf("+\n\n");
    }

    //write grid out as an image
	void gridToImage(String fileName) throws IOException {
        BufferedImage dstImage =
                new BufferedImage(rows, columns, BufferedImage.TYPE_INT_ARGB);
        //integer values from 0 to 255.
        int a=0;
        int g=0;//green
        int b=0;//blue
        int r=0;//red

		for( int i=0; i<rows; i++ ) {
			for( int j=0; j<columns; j++ ) {
			     g=0;//green
			     b=0;//blue
			     r=0;//red

				switch (grid[i][j]) {
					case 0:
		                break;
		            case 1:
		            	g=255;
		                break;
		            case 2:
		                b=255;
		                break;
		            case 3:
		                r = 255;
		                break;
		            default:
		                break;
				
				}
		                // Set destination pixel to mean
		                // Re-assemble destination pixel.
		              int dpixel = (0xff000000)
		                		| (a << 24)
		                        | (r << 16)
		                        | (g<< 8)
		                        | b; 
		              dstImage.setRGB(i, j, dpixel); //write it out
			}}
		
        File dstFile = new File(fileName);
        ImageIO.write(dstImage, "png", dstFile);
	}

}
