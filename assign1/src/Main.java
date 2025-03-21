import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        int lin, col, op;

        do {
            System.out.println("\n1. Multiplication");
            System.out.println("2. Line Multiplication");
            System.out.println("Selection?: ");
            op = scanner.nextInt();

            if (op == 0)
                break;

            System.out.print("Dimensions: lins=cols ? ");
            lin = scanner.nextInt();
            col = lin;

            switch (op) {
                case 1:
                    onMult(lin, col);
                    break;
                case 2:
                    onMultLine(lin, col);
                    break;
                default:
                    System.out.println("Invalid option");
                    break;
            }
        } while (op != 0);

        scanner.close();
    }

    public static void onMult(int m_ar, int m_br) {
        double[] pha = new double[m_ar * m_ar];
        double[] phb = new double[m_ar * m_ar];
        double[] phc = new double[m_ar * m_ar];

        // Initialize matrices pha and phb
        initializeMatrix(pha, m_ar, 1.0);
        initializeMatrix(phb, m_br, 1.0, true);

        long Time1 = System.currentTimeMillis();

        // Perform matrix multiplication
        multiplyMatrices(pha, phb, phc, m_ar, m_br);

        long Time2 = System.currentTimeMillis();

        double Final_time = (Time2 - Time1) / 1000.0;
        System.out.printf("Time: %.3f seconds%n%n", Final_time);

        // Display result matrix
        displayResultMatrix(phc, m_ar, m_br);
    }

    public static void onMultLine(int m_ar, int m_br) {
        double[] pha = new double[m_ar * m_ar];
        double[] phb = new double[m_ar * m_ar];
        double[] phc = new double[m_ar * m_ar];

        // Initialize matrices pha and phb
        initializeMatrix(pha, m_ar, 1.0);
        initializeMatrix(phb, m_br, 1.0, true);

        long Time1 = System.currentTimeMillis();

        // Perform line-by-line matrix multiplication
        multiplyMatricesLine(pha, phb, phc, m_ar, m_br);

        long Time2 = System.currentTimeMillis();

        double Final_time = (Time2 - Time1) / 1000.0;
        System.out.printf("Time: %.3f seconds%n%n", Final_time);

        // Display result matrix
        displayResultMatrix(phc, m_ar, m_br);
    }

    private static void initializeMatrix(double[] matrix, int size, double value) {
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                matrix[i * size + j] = value;
            }
        }
    }

    private static void initializeMatrix(double[] matrix, int size, double value, boolean increment) {
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                matrix[i * size + j] = increment ? i + 1 : value;
            }
        }
    }

    private static void multiplyMatrices(double[] pha, double[] phb, double[] phc, int m_ar, int m_br) {
        for (int i = 0; i < m_ar; i++) {
            for (int j = 0; j < m_br; j++) {
                double temp = 0;
                for (int k = 0; k < m_ar; k++) {
                    temp += pha[i * m_ar + k] * phb[k * m_br + j];
                }
                phc[i * m_ar + j] = temp;
            }
        }
    }

    private static void multiplyMatricesLine(double[] pha, double[] phb, double[] phc, int m_ar, int m_br) {
        for (int i = 0; i < m_ar; i++) {
            for (int k = 0; k < m_ar; k++) {
                double temp = pha[i * m_ar + k];
                for (int j = 0; j < m_br; j++) {
                    phc[i * m_ar + j] += temp * phb[k * m_br + j];
                }
            }
        }
    }

    private static void displayResultMatrix(double[] matrix, int m_ar, int m_br) {
        System.out.println("Result Matrix: ");
        for (int i = 0; i < 1; i++) {
            for (int j = 0; j < Math.min(10, m_ar); j++) {
                System.out.print(matrix[i * m_ar + j] + " ");
            }
            System.out.println();
        }
    }
}