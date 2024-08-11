//Copyright M.M.Kuttel 2024 CSC2002S, UCT
package serialAbelianSandpile;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;
import java.util.concurrent.RecursiveTask;

import javax.imageio.ImageIO;

import serialAbelianSandpile.GridParallel;

//This class is for the grid for the Abelian Sandpile cellular automaton
public class GridParallel extends RecursiveTask<int[][]>{
	static final int SEQUENTIAL_CUTOFF= 16;
	public boolean change;
	public boolean finished;
	int rows, columns;
	int lo, hi;
	int[][] leftGrid;
	int[][] rightGrid;
	private int [][] grid; //grid 
	private int [][] updateGrid;//grid for next time step
	private static final ForkJoinPool fjPool = ForkJoinPool.commonPool();
	//int ans = fjPool.invoke(new GridParallel(arr,0,arr.length));
    
	public GridParallel(int w, int h) {
		rows = w+2; //for the "sink" border
		columns = h+2; //for the "sink" border
		grid = new int[this.rows][this.columns];
		updateGrid=new int[this.rows][this.columns];
		/* grid  initialization */
		for(int i=0; i<this.rows; i++ ) {
			for( int j=0; j<this.columns; j++ ) {
				grid[i][j]=0;
				updateGrid[i][j]=0;
			}
		}
	}

	public GridParallel(int[][] newGrid, int startRow, int endRow) {
		rows = (endRow - startRow); //for the "sink" border
		columns = newGrid[0].length; //for the "sink" border
		hi = endRow;
		lo = startRow;
		grid = new int[newGrid.length][columns];
		updateGrid=new int[newGrid.length][columns];

		/* grid  initialization */
		for(int i=0; i<this.rows; i++ ) {
			for( int j=0; j<this.columns; j++ ) {
				grid[i][j]=0;
				updateGrid[i][j]=0;
			}
		}
		//don't copy over sink border
		for(int i=1; i<rows-1; i++ ) {
			for( int j=1; j<columns-1; j++ ) {
				this.grid[i][j]=newGrid[startRow+i-1][j-1];
			}
		}
	}

	public GridParallel(int[][] newGrid) {
		this(newGrid.length,newGrid[0].length); //call constructor above
		//don't copy over sink border
		for(int i=1; i<rows-1; i++ ) {
			for( int j=1; j<columns-1; j++ ) {
				this.grid[i][j]=newGrid[i-1][j-1];
			}
		}
		
	}

	
	public GridParallel(GridParallel copyGrid) {
		this(copyGrid.rows,copyGrid.columns); //call constructor above
		/* grid  initialization */
		for(int i=0; i<rows; i++ ) {
			for( int j=0; j<columns; j++ ) {
				this.grid[i][j]=copyGrid.get(i,j);
			}
		}
	}

	protected int[][] compute(){
		if((hi-lo) < SEQUENTIAL_CUTOFF) {
			for( int i = 1; i<rows-1; i++ ) {
				for( int j = 1; j<columns-1; j++ ) {
					updateGrid[i][j] = (grid[i][j] % 4) + 
							(grid[i-1][j] / 4) +
							grid[i+1][j] / 4 +
							grid[i][j-1] / 4 + 
							grid[i][j+1] / 4;
			}} //end nested for
			return updateGrid;
		}
		  else {
			int mid = (hi + lo) /2;

			GridParallel leftTask = new GridParallel(grid, lo, mid);
        	GridParallel rightTask = new GridParallel(grid, mid, hi);

        	// Fork the left task and compute the right task
        	leftTask.fork();
        	int[][] rightResult = rightTask.compute();
        	int[][] leftResult = leftTask.join();
			// Merge the results from left and right grids into updateGrid
			for (int i = lo + 1; i <= mid; i++) {
				for (int j = 1; j < columns - 1; j++) {
					if(updateGrid[i][j] != leftResult[i - lo][j])
					{
						updateGrid[i][j] = leftResult[i - lo][j];
						change = true;
					}
				}
			}
	
			for (int i = mid + 1; i <= hi; i++) {
				for (int j = 1; j < columns - 1; j++) {
					if(updateGrid[i][j] != rightResult[i - mid][j])
					{
						updateGrid[i][j] = rightResult[i - mid][j];
						change = true;
					}
				}
			}
			System.out.println("reporting:");
			if(change)
			{
				System.out.println("not done yet");
				finished = false;
			}
			else{
				System.out.println("done now");
				finished = true;
			}
			return updateGrid;
		  }}
	
	public int getRows() {
		return rows-2; //less the sink
	}

	public int getColumns() {
		return columns-2;//less the sink
	}


	int get(int i, int j) {
		return this.grid[i][j];
	}

	void setAll(int value) {
		//borders are always 0
		for( int i = 1; i<rows-1; i++ ) {
			for( int j = 1; j<columns-1; j++ ) 			
				grid[i][j]=value;
			}
	}
	

	//for the next timestep - copy updateGrid into grid
	public void nextTimeStep() {
		for(int i=1; i<rows-1; i++ ) {
			for( int j=1; j<columns-1; j++ ) {
				this.grid[i][j]=updateGrid[i][j];
			}
		}
	}
	
	//key method to calculate the next update grid
	boolean update() {
		fjPool.invoke(new GridParallel(grid,0,rows-2));
		if(changed()){nextTimeStep();}
		return change;
	}

	boolean complete()
	{
		return finished;
	}
	
	boolean changed()
	{
		change = false;
		for(int i=1; i<rows-1; i++ ) {
			for( int j=1; j<columns-1; j++ ) {
				if(this.grid[i][j]!=updateGrid[i][j])
				change = true;
				return true;
			}
		}
		return false;
	}
	
	//display the grid in text format
	void printGrid( ) {
		int i,j;
		//not border is not printed
		System.out.printf("Grid:\n");
		System.out.printf("+");
		for( j=1; j<columns-1; j++ ) System.out.printf("  --");
		System.out.printf("+\n");
		for( i=1; i<rows-1; i++ ) {
			System.out.printf("|");
			for( j=1; j<columns-1; j++ ) {
				if ( grid[i][j] > 0) 
					System.out.printf("%4d", grid[i][j] );
				else
					System.out.printf("    ");
			}
			System.out.printf("|\n");
		}
		System.out.printf("+");
		for( j=1; j<columns-1; j++ ) System.out.printf("  --");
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
