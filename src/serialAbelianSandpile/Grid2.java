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
    private int[][] temp;
    int avail = Runtime.getRuntime().availableProcessors() - 1;
    public int threshold = 50; // Adjust this threshold for optimal performance

    public Grid2(int w, int h) {
        rows = w + 2; 
        columns = h + 2; 
        grid = new int[this.rows][this.columns];
        updateGrid = new int[this.rows][this.columns];
        threshold = rows/avail;
        for(int i = 0; i < this.rows; i++) {
            for(int j = 0; j < this.columns; j++) {
                grid[i][j] = 0;
                updateGrid[i][j] = 0;
            }
        }
    }

    public Grid2(int[][] newGrid) {
        this(newGrid.length, newGrid[0].length); 
        threshold = rows/avail;
        for(int i = 1; i < rows - 1; i++) {
            for(int j = 1; j < columns - 1; j++) {
                this.grid[i][j] = newGrid[i - 1][j - 1];
            }
        }
    }

    public Grid2(Grid2 copyGrid) {
        this(copyGrid.rows - 2, copyGrid.columns - 2);
        threshold = rows/avail; 
        for(int i = 0; i < rows; i++) {
            for(int j = 0; j < columns; j++) {
                this.grid[i][j] = copyGrid.get(i, j);
            }
        }
    }

    public int getRows() {
        return rows - 2; 
    }

    public int getColumns() {
        return columns - 2;
    }

    int get(int i, int j) {
        return this.grid[i][j];
    }

    void setAll(int value) {
        for(int i = 1; i < rows - 1; i++) {
            for(int j = 1; j < columns - 1; j++) {
                grid[i][j] = value;
            }
        }
    }

    public void nextTimeStep() {
        temp = grid;
        grid = updateGrid;
        updateGrid = temp;
    }

    public boolean update() {
        ForkJoinPool pool = ForkJoinPool.commonPool();
        boolean hasChanged = pool.invoke(new UpdateTask(1, rows - 1));
        if (hasChanged) {
            nextTimeStep();
        }
        return hasChanged;
    }

    private class UpdateTask extends RecursiveTask<Boolean> {
        private final int startRow, endRow;
    
        public UpdateTask(int startRow, int endRow) {
            this.startRow = startRow;
            this.endRow = endRow;
        }
    
        @Override
        protected Boolean compute() {
            if ((endRow - startRow) <= threshold) {
                // Process the grid segment sequentially
                boolean change=false;
		        //do not update border
		        for( int i = startRow; i<endRow; i++ ) {
			        for( int j = 1; j<columns-1; j++ ) {
				        updateGrid[i][j] = (grid[i][j] % 4) + 
					        	(grid[i-1][j] / 4) +
					        	grid[i+1][j] / 4 +
					        	grid[i][j-1] / 4 + 
					        	grid[i][j+1] / 4;
				        if (grid[i][j]!=updateGrid[i][j]) {  
				        	change=true;
				        }
		}} //end nested for
                return change;
            } else {
                // Split the task into two subtasks
                int midRow = (startRow + endRow) / 2;
    
                UpdateTask topTask = new UpdateTask(startRow, midRow);
                UpdateTask bottomTask = new UpdateTask(midRow, endRow);
    
                topTask.fork(); // Fork top task
                boolean bottomResult = bottomTask.compute(); // Compute bottom task
                boolean topResult = topTask.join(); // Join top task
    
                return topResult || bottomResult;
            }
        }
    }


    void printGrid() {
        int i, j;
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

    void gridToImage(String fileName) throws IOException {
        BufferedImage dstImage = new BufferedImage(rows, columns, BufferedImage.TYPE_INT_ARGB);
        int a = 0;
        int g = 0;
        int b = 0;
        int r = 0;

        for(int i = 0; i < rows; i++) {
            for(int j = 0; j < columns; j++) {
                g = 0;
                b = 0;
                r = 0;

                switch (grid[i][j]) {
                    case 0:
                        break;
                    case 1:
                        g = 255;
                        break;
                    case 2:
                        b = 255;
                        break;
                    case 3:
                        r = 255;
                        break;
                    default:
                        break;
                }

                int dpixel = (0xff000000)
                            | (a << 24)
                            | (r << 16)
                            | (g << 8)
                            | b;
                dstImage.setRGB(i, j, dpixel);
            }
        }

        File dstFile = new File(fileName);
        ImageIO.write(dstImage, "png", dstFile);
    }

}
