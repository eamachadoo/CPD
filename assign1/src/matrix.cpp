#include <stdio.h>
#include <iostream>
#include <iomanip>
#include <time.h>
#include <cstdlib>
#include <papi.h>
#include <omp.h>
#include <chrono>

using namespace std;

#define SYSTEMTIME clock_t


void OnMult(int m_ar, int m_br) 
{
	
	SYSTEMTIME Time1, Time2;
	
	char st[100];
	double temp;
	int i, j, k;

	double *pha, *phb, *phc;
	

		
    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
	phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
	phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

	for(i=0; i<m_ar; i++)
		for(j=0; j<m_ar; j++)
			pha[i*m_ar + j] = (double)1.0;



	for(i=0; i<m_br; i++)
		for(j=0; j<m_br; j++)
			phb[i*m_br + j] = (double)(i+1);



    Time1 = clock();

	for(i=0; i<m_ar; i++)
	{	for( j=0; j<m_br; j++)
		{	temp = 0;
			for( k=0; k<m_ar; k++)
			{	
				temp += pha[i*m_ar+k] * phb[k*m_br+j];
			}
			phc[i*m_ar+j]=temp;
		}
	}


    Time2 = clock();
	sprintf(st, "Time: %3.3f seconds\n", (double)(Time2 - Time1) / CLOCKS_PER_SEC);
	cout << st;

	// display 10 elements of the result matrix to verify correctness
	cout << "Result matrix: " << endl;
	for(i=0; i<1; i++)
	{	for(j=0; j<min(10,m_br); j++)
			cout << phc[j] << " ";
	}
	cout << endl;

    free(pha);
    free(phb);
    free(phc);
	
	
}

// add code here for line x line matriz multiplication
double OnMultLine(int m_ar, int m_br) 
{
    SYSTEMTIME Time1, Time2;
    char st[100];
    double temp;
    int i, j, k;

    double *pha, *phb, *phc;

    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    for(i=0; i<m_ar; i++)
        for(j=0; j<m_ar; j++)
            pha[i*m_ar + j] = (double)1.0;

    for(i=0; i<m_br; i++)
        for(j=0; j<m_br; j++)
            phb[i*m_br + j] = (double)(i+1);

    auto start = chrono::high_resolution_clock::now();

    for(i=0; i<m_ar; i++)
    {
        for(k=0; k<m_ar; k++)
        {
            temp = pha[i*m_ar+k];
            for( j=0; j<m_br; j++)
            {   
                phc[i*m_ar+j] += temp * phb[k*m_br+j];
            }
        }
    }

    auto end = chrono::high_resolution_clock::now();

    chrono::duration<double> elapsed = end - start;


    cout << "Tempo: " << elapsed.count() << " segundos" << endl;

    cout << "Result matrix: " << endl;
    for(i=0; i<1; i++)
    {   
        for(j=0; j<min(10,m_br); j++)
            cout << phc[j] << " ";
    }
    cout << endl;

    free(pha);
    free(phb);
    free(phc);
    
    return elapsed.count();
}

// add code here for block x block matriz multiplication
void OnMultBlock(int m_ar, int m_br, int bkSize)
{

    SYSTEMTIME Time1, Time2;

    char st[100];
    int i, j, k, ii, jj, kk;

    double *pha, *phb, *phc;

    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    for(i=0; i < m_ar; i++)
        for(j=0; j < m_ar; j++)
            pha[i * m_ar + j] = (double)1.0;



    for(i=0; i < m_br; i++)
        for(j=0; j < m_br; j++)
            phb[i * m_br + j] = (double)(i + 1);

    Time1 = clock();

    for (ii=0; ii < m_ar; ii+=bkSize) {
        for (kk=0; kk < m_ar; kk+=bkSize) {
            for (jj=0; jj < m_br; jj+=bkSize) {
                for (i = ii ; i < ii + bkSize ; i++) {
                    for (k = kk; k < kk + bkSize; ++k) {
                        for (j = jj ; j < jj + bkSize ; j++) {
                            phc[i * m_ar + j] += pha[i * m_ar + k] * phb[k * m_br + j];
                        }
                    }
                }
            }
        }
    }

    Time2 = clock();
    sprintf(st, "Time: %3.3f seconds\n", (double)(Time2 - Time1) / CLOCKS_PER_SEC);
    cout << st;

    cout << "Result matrix: " << endl;
    for(i=0; i<1; i++)
    {    for(j=0; j<min(10,m_br); j++)
            cout << phc[j] << " ";
    }
    cout << endl;

    free(pha);
    free(phb);
    free(phc);

}   

double OnMultLineParallel1Pragma(int m_ar, int m_br) 
{
	
	SYSTEMTIME Time1, Time2;
	
	double temp;
	int i, j, k;

	double *pha, *phb, *phc;
	

		
    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
	phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
	phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

	for(i=0; i<m_ar; i++)
		for(j=0; j<m_ar; j++)
			pha[i*m_ar + j] = (double)1.0;



	for(i=0; i<m_br; i++)
		for(j=0; j<m_br; j++)
			phb[i*m_br + j] = (double)(i+1);



    auto start = chrono::high_resolution_clock::now();


    #pragma omp parallel for private(i, j, k, temp)
	for(i=0; i<m_ar; i++)
	    {
		for(k=0; k<m_ar; k++)
		{
		    temp = pha[i*m_ar+k];
		    for( j=0; j<m_br; j++)
		    {   
		        phc[i*m_ar+j] += temp * phb[k*m_br+j];
		    }
		}
	    }


    auto end = chrono::high_resolution_clock::now();

    chrono::duration<double> elapsed = end - start;


    cout << "Tempo: " << elapsed.count() << " segundos" << endl;

	// display 10 elements of the result matrix to verify correctness
	cout << "Result matrix: " << endl;
	for(i=0; i<1; i++)
	{	for(j=0; j<min(10,m_br); j++)
			cout << phc[j] << " ";
	}
	cout << endl;

    free(pha);
    free(phb);
    free(phc);
    
    return elapsed.count();
	
	
}

// add code here for line x line matriz multiplication
double OnMultLineParallel2Pragma(int m_ar, int m_br) 
{
    SYSTEMTIME Time1, Time2;
    char st[100];
    double temp;
    int i, j, k;
    int tid;

    double *pha, *phb, *phc;

    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    for(i=0; i<m_ar; i++)
        for(j=0; j<m_ar; j++)
            pha[i*m_ar + j] = (double)1.0;

    for(i=0; i<m_br; i++)
        for(j=0; j<m_br; j++)
            phb[i*m_br + j] = (double)(i+1);

    auto start = chrono::high_resolution_clock::now();
    
    #pragma omp parallel private(i, k, temp)
    for(i=0; i<m_ar; i++)
    {
        for(k=0; k<m_ar; k++)
        {
            temp = pha[i*m_ar+k];
            #pragma omp for
            for( j=0; j<m_br; j++)
            {   
                phc[i*m_ar+j] += temp * phb[k*m_br+j];
            }
        }
    }

    auto end = chrono::high_resolution_clock::now();

    chrono::duration<double> elapsed = end - start;


    cout << "Tempo: " << elapsed.count() << " segundos" << endl;

    cout << "Result matrix: " << endl;
    for(i=0; i<1; i++)
    {   
        for(j=0; j<min(10,m_br); j++)
            cout << phc[j] << " ";
    }
    cout << endl;

    free(pha);
    free(phb);
    free(phc);
    
    return elapsed.count();
}


void handle_error (int retval)
{
  printf("PAPI error %d: %s\n", retval, PAPI_strerror(retval));
  exit(1);
}

void init_papi() {
  int retval = PAPI_library_init(PAPI_VER_CURRENT);
  if (retval != PAPI_VER_CURRENT && retval < 0) {
    printf("PAPI library version mismatch!\n");
    exit(1);
  }
  if (retval < 0) handle_error(retval);

  std::cout << "PAPI Version Number: MAJOR: " << PAPI_VERSION_MAJOR(retval)
            << " MINOR: " << PAPI_VERSION_MINOR(retval)
            << " REVISION: " << PAPI_VERSION_REVISION(retval) << "\n";
}


int main (int argc, char *argv[])
{
    char c;
    int lin, col, blockSize;
    int op;
    
    int EventSet = PAPI_NULL;
    long long values[2];
    int ret;

    ret = PAPI_library_init( PAPI_VER_CURRENT );
    if ( ret != PAPI_VER_CURRENT )
        std::cout << "FAIL" << endl;

    ret = PAPI_create_eventset(&EventSet);
    if (ret != PAPI_OK) cout << "ERROR: create eventset" << endl;

    ret = PAPI_add_event(EventSet,PAPI_L1_DCM );
    if (ret != PAPI_OK) cout << "ERROR: PAPI_L1_DCM" << endl;

    ret = PAPI_add_event(EventSet,PAPI_L2_DCM);
    if (ret != PAPI_OK) cout << "ERROR: PAPI_L2_DCM" << endl;

    op = 1;
    do {
        cout << endl << "1. Serial Multiplication" << endl;
        cout << "2. Serial Line Multiplication" << endl;
        cout << "3. Block Multiplication" << endl;
        cout << "4. Parallel Line Multiplication 1 pragma" << endl;
        cout << "5. Parallel Line Multiplication 2 pragma" << endl;
        cout << "6. Comparison between 2, 4 and 5" << endl;
        cout << "Selection?: ";
        cin >> op;
        if (op == 0)
            break;
        printf("Matrix Size? ");
        cin >> lin;
        col = lin;

        double timeSerial = 0, timeParallel1 = 0, timeParallel2 = 0, timeParallel = 0;
        omp_set_num_threads(6);
        int numThreads = omp_get_max_threads();

        // Start PAPI Counting
        ret = PAPI_start(EventSet);
        if (ret != PAPI_OK) cout << "ERROR: Start PAPI" << endl;

        switch (op) {
            case 1: {
                OnMult(lin, col);
                break;
            }
            case 2: {
                OnMultLine(lin, col);  
                break;
            }
            case 3: {
                cout << "Block Size? ";
                cin >> blockSize;
                OnMultBlock(lin, col, blockSize);  
                break;
            }
            case 4: {
                OnMultLineParallel1Pragma(lin, col);
                break;
            }
            case 5: {
                OnMultLineParallel2Pragma(lin, col);  
                break;
            }
            case 6:{
            	timeSerial = OnMultLine(lin,col);  
                timeParallel1 = OnMultLineParallel1Pragma(lin, col);
                timeParallel2 = OnMultLineParallel2Pragma(lin, col);
                break;
                }
        }

        ret = PAPI_stop(EventSet, values);
        if (ret != PAPI_OK) cout << "ERROR: Stop PAPI" << endl;
        printf("L1 DCM: %lld \n", values[0]);
        printf("L2 DCM: %lld \n", values[1]);

        ret = PAPI_reset(EventSet);
        if (ret != PAPI_OK)
            std::cout << "FAIL reset" << endl; 

        // Compute Performance Metrics
        if (timeSerial > 0 && timeParallel1 > 0 && timeParallel2 > 0) {
            double mflopsSerial = (2.0 * lin * lin * lin) / (timeSerial * 1e6);
            double mflopsParallel1 = (2.0 * lin * lin * lin) / (timeParallel1 * 1e6);
            double mflopsParallel2 = (2.0 * lin * lin * lin) / (timeParallel2 * 1e6);
            
            double speedup1 = timeSerial / timeParallel1;
            double speedup2 = timeSerial / timeParallel2;
            
            double efficiency1 = speedup1 / numThreads;
            double efficiency2 = speedup2 / numThreads;

            cout << "\n🔹 Performance Metrics:\n";
            cout << "🔹 Serial Time (Line Multiplication): " << timeSerial << " sec\n";
            cout << "🔹 Parallel Time (1 pragma): " << timeParallel1 << " sec\n";
            cout << "🔹 Parallel Time (2 pragmas): " << timeParallel2 << " sec\n";

            cout << "\n🔹 Speedup:\n";
            cout << "🔹 Speedup (1 pragma): " << speedup1 << "\n";
            cout << "🔹 Speedup (2 pragmas): " << speedup2 << "\n";

            cout << "\n🔹 Efficiency:\n";
            cout << "🔹 Efficiency (1 pragma): " << efficiency1 * 100 << " %\n";
            cout << "🔹 Efficiency (2 pragmas): " << efficiency2 * 100 << " %\n";

            cout << "\n🔹 MFLOPS:\n";
            cout << "🔹 MFLOPS (Serial): " << mflopsSerial << "\n";
            cout << "🔹 MFLOPS (1 pragma): " << mflopsParallel1 << "\n";
            cout << "🔹 MFLOPS (2 pragmas): " << mflopsParallel2 << "\n";
        }


    } while (op != 0);

    ret = PAPI_remove_event(EventSet, PAPI_L1_DCM);
    if (ret != PAPI_OK) std::cout << "FAIL remove event" << endl; 

    ret = PAPI_remove_event(EventSet, PAPI_L2_DCM);
    if (ret != PAPI_OK) std::cout << "FAIL remove event" << endl; 

    ret = PAPI_destroy_eventset(&EventSet);
    if (ret != PAPI_OK) std::cout << "FAIL destroy" << endl;

    return 0;
}

