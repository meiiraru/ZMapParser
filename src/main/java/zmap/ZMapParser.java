package zmap;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class ZMapParser {

    public record Point3D(double x, double y, double z) {}

    public static class ZMapGrid {
        int numCols;
        int numRows;
        double xMin, xMax, yMin, yMax;
        double nullValue;
        double[][] zValues;

        public ZMapGrid(int cols, int rows, double xMin, double xMax, double yMin, double yMax, double nullValue) {
            this.numCols = cols;
            this.numRows = rows;
            this.xMin = xMin;
            this.xMax = xMax;
            this.yMin = yMin;
            this.yMax = yMax;
            this.nullValue = nullValue;
            this.zValues = new double[rows][cols];
        }

        public boolean isNull(double value) {
            return Math.abs(value - nullValue) < 1e-6;
        }
    }

    public static ZMapGrid parse(String filePath) throws IOException {
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            boolean inHeader = false;
            ZMapGrid grid = null;

            //read header
            while ((line = reader.readLine()) != null) {
                if (line.trim().startsWith("@Grid HEADER")) {
                    inHeader = true;
                    continue;
                }
                if (inHeader) {
                    //grab null value and dimensions
                    if (line.trim().startsWith("15,")) {
                        String[] parts = line.trim().split("\\s*,\\s*|\\s+");
                        double nullValue = Double.parseDouble(parts[1]);

                        line = reader.readLine();
                        parts = line.trim().split("\\s*,\\s*|\\s+");
                        int cols = Integer.parseInt(parts[0]);
                        int rows = Integer.parseInt(parts[1]);
                        double xMin = Double.parseDouble(parts[2]);
                        double xMax = Double.parseDouble(parts[3]);
                        double yMin = Double.parseDouble(parts[4]);
                        double yMax = Double.parseDouble(parts[5]);

                        grid = new ZMapGrid(cols, rows, xMin, xMax, yMin, yMax, nullValue);
                    }

                    //end of header
                    if (line.trim().equals("@"))
                        break;
                }
            }

            if (grid == null)
                throw new IOException("Failed to parse ZMAP header");

            //read Z-values data
            Scanner scanner = new Scanner(reader);
            for (int r = 0; r < grid.numRows; r++) {
                for (int c = 0; c < grid.numCols; c++) {
                    if (scanner.hasNextDouble())
                        grid.zValues[r][c] = scanner.nextDouble();
                    else
                        throw new IOException("Unexpected end of data or invalid format");
                }
            }

            return grid;
        }
    }

    public static void exportToObj(ZMapGrid grid, String outputPath) throws IOException {
        System.out.println("Generating OBJ file...");

        List<Point3D> vertices = new ArrayList<>();
        int[][] vertexIndexMap = new int[grid.numRows][grid.numCols];
        int currentVertexIndex = 1;

        double xStep = (grid.xMax - grid.xMin) / (grid.numCols - 1);
        double yStep = (grid.yMax - grid.yMin) / (grid.numRows - 1);

        //generate vertices
        for (int r = 0; r < grid.numRows; r++) {
            for (int c = 0; c < grid.numCols; c++) {
                double z = grid.zValues[r][c];
                if (!grid.isNull(z)) {
                    double y = grid.yMax - (r * yStep);
                    double x = grid.xMin + (c * xStep);
                    vertices.add(new Point3D(x, y, z));
                    vertexIndexMap[r][c] = currentVertexIndex++;
                }
            }
        }

        System.out.println("Generated " + vertices.size() + " vertices");

        //write obj
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(outputPath))) {
            writer.write("# Generated from ZMAP file\n");
            writer.write("# Vertices: " + vertices.size() + "\n");

            //write all vertices
            for (Point3D v : vertices)
                writer.write(String.format("v %.4f %.4f %.4f\n", v.x(), v.y(), v.z()));

            writer.write("\n# Faces\n");

            //generate quad faces
            int faceCount = 0;
            for (int r = 0; r < grid.numRows - 1; r++) {
                for (int c = 0; c < grid.numCols - 1; c++) {
                    int v1 = vertexIndexMap[r][c];
                    int v2 = vertexIndexMap[r][c + 1];
                    int v3 = vertexIndexMap[r + 1][c];
                    int v4 = vertexIndexMap[r + 1][c + 1];

                    //if any corner was null, skip face
                    if (v1 == 0 || v2 == 0 || v3 == 0 || v4 == 0)
                        continue;

                    writer.write(String.format("f %d %d %d %d\n", v1, v2, v4, v3));
                    faceCount++;
                }
            }

            System.out.println("Generated " + faceCount + " faces");
        }

        System.out.println("Successfully wrote OBJ file to: " + outputPath);
    }

    public static void main(String... args) {
        try {
            String inputZMapFile = args.length > 0 ? args[0] : "./input.zmap";

            ZMapGrid grid = parse(inputZMapFile);
            System.out.println("Successfully parsed ZMAP file");
            System.out.printf("Dimensions: %d cols x %d rows\n", grid.numCols, grid.numRows);

            Path inputFile = Path.of(inputZMapFile);
            String filename = inputFile.getFileName().toString();
            String outputName = filename.contains(".") ? filename.substring(0, filename.lastIndexOf('.')) : filename;
            exportToObj(grid, "./" + outputName + ".obj");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}