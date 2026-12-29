import { Student, getTodayISO } from '../types';

export const DEMO_STUDENT_PREFIX = 'demo_stu_';

interface SeedSpec {
  name: string;
  rollNo: string;
  system: 'PACTA' | 'FEDERAL' | 'CAMBRIDGE';
  classLevel: string;
  group: string;
  monthlyFee: number;
  guardianName: string;
  guardianPhone: string;
  address: string;
}

const SPECS: SeedSpec[] = [
  // KG / Prep (2)
  { name: 'Hamza Bilal', rollNo: 'KG-01', system: 'PACTA', classLevel: 'KG / Prep', group: 'General', monthlyFee: 2500, guardianName: 'Bilal Mahmood', guardianPhone: '0300-4110201', address: 'Model Town, Lahore' },
  { name: 'Zainab Fatima', rollNo: 'KG-02', system: 'PACTA', classLevel: 'KG / Prep', group: 'General', monthlyFee: 2500, guardianName: 'Tariq Javed', guardianPhone: '0321-4110202', address: 'Johar Town, Lahore' },
  // 1st (2)
  { name: 'Ayan Qureshi', rollNo: '1-01', system: 'PACTA', classLevel: '1st', group: 'General', monthlyFee: 2800, guardianName: 'Salman Qureshi', guardianPhone: '0301-5120301', address: 'Samanabad, Lahore' },
  { name: 'Hoorain Ali', rollNo: '1-02', system: 'PACTA', classLevel: '1st', group: 'General', monthlyFee: 2800, guardianName: 'Asif Ali', guardianPhone: '0333-5120302', address: 'Gulberg III, Lahore' },
  // 2nd (2)
  { name: 'Rayyan Shah', rollNo: '2-01', system: 'PACTA', classLevel: '2nd', group: 'General', monthlyFee: 3000, guardianName: 'Kamran Shah', guardianPhone: '0302-6130401', address: 'Iqbal Town, Lahore' },
  { name: 'Ayesha Siddiqui', rollNo: '2-02', system: 'PACTA', classLevel: '2nd', group: 'General', monthlyFee: 3000, guardianName: 'Imran Siddiqui', guardianPhone: '0345-6130402', address: 'Wapda Town, Lahore' },
  // 3rd (2)
  { name: 'Umer Farooq', rollNo: '3-01', system: 'PACTA', classLevel: '3rd', group: 'General', monthlyFee: 3200, guardianName: 'Farooq Ahmad', guardianPhone: '0300-7140501', address: 'Bahria Town, Rawalpindi' },
  { name: 'Maryam Nawaz', rollNo: '3-02', system: 'FEDERAL', classLevel: '3rd', group: 'General', monthlyFee: 3200, guardianName: 'Nawaz Akram', guardianPhone: '0322-7140502', address: 'Chaklala Scheme III, Rwp' },
  // 4th (2)
  { name: 'Saadullah Khan', rollNo: '4-01', system: 'FEDERAL', classLevel: '4th', group: 'General', monthlyFee: 3400, guardianName: 'Hidayat Khan', guardianPhone: '0331-8150601', address: 'Sector G-9, Islamabad' },
  { name: 'Eman Raza', rollNo: '4-02', system: 'PACTA', classLevel: '4th', group: 'General', monthlyFee: 3400, guardianName: 'Raza Hussain', guardianPhone: '0304-8150602', address: 'Peoples Colony, Faisalabad' },
  // 5th (2)
  { name: 'Talha Zubair', rollNo: '5-01', system: 'PACTA', classLevel: '5th', group: 'General', monthlyFee: 3600, guardianName: 'Zubair Hassan', guardianPhone: '0300-9160701', address: 'Cantt, Multan' },
  { name: 'Anumta Tariq', rollNo: '5-02', system: 'PACTA', classLevel: '5th', group: 'General', monthlyFee: 3600, guardianName: 'Tariq Mehmood', guardianPhone: '0321-9160702', address: 'Satellite Town, Gujranwala' },
  // 6th (3)
  { name: 'Abdullah Nadeem', rollNo: '6-01', system: 'PACTA', classLevel: '6th', group: 'General', monthlyFee: 4000, guardianName: 'Nadeem Akhtar', guardianPhone: '0301-2170801', address: 'Shadman, Lahore' },
  { name: 'Khadija Usman', rollNo: '6-02', system: 'PACTA', classLevel: '6th', group: 'General', monthlyFee: 4000, guardianName: 'Usman Ghani', guardianPhone: '0334-2170802', address: 'DHA Phase 4, Lahore' },
  { name: 'Daniyal Arif', rollNo: '6-03', system: 'FEDERAL', classLevel: '6th', group: 'General', monthlyFee: 4000, guardianName: 'Arif Rasheed', guardianPhone: '0345-2170803', address: 'Sector F-10, Islamabad' },
  // 7th (3)
  { name: 'Hassan Raza', rollNo: '7-01', system: 'PACTA', classLevel: '7th', group: 'General', monthlyFee: 4200, guardianName: 'Mujahid Raza', guardianPhone: '0300-3180901', address: 'Garden Town, Lahore' },
  { name: 'Noor-ul-Ain', rollNo: '7-02', system: 'PACTA', classLevel: '7th', group: 'General', monthlyFee: 4200, guardianName: 'Waqas Ahmad', guardianPhone: '0323-3180902', address: 'Faisal Town, Lahore' },
  { name: 'Shehryar Malik', rollNo: '7-03', system: 'FEDERAL', classLevel: '7th', group: 'General', monthlyFee: 4200, guardianName: 'Sajid Malik', guardianPhone: '0332-3180903', address: 'Saddar, Rawalpindi' },
  // 8th (3)
  { name: 'Moiz Khalid', rollNo: '8-01', system: 'PACTA', classLevel: '8th', group: 'General', monthlyFee: 4500, guardianName: 'Khalid Pervez', guardianPhone: '0302-4191001', address: 'Cavalry Ground, Lahore' },
  { name: 'Amna Iftikhar', rollNo: '8-02', system: 'PACTA', classLevel: '8th', group: 'General', monthlyFee: 4500, guardianName: 'Iftikhar Alam', guardianPhone: '0321-4191002', address: 'Muslim Town, Lahore' },
  { name: 'Zohaib Aslam', rollNo: '8-03', system: 'FEDERAL', classLevel: '8th', group: 'General', monthlyFee: 4500, guardianName: 'Aslam Javed', guardianPhone: '0333-4191003', address: 'Sector I-8, Islamabad' },
  // 9th (7)
  { name: 'Ahmed Ali Khan', rollNo: '9-01', system: 'PACTA', classLevel: '9th', group: 'Matric Science (Biology)', monthlyFee: 5500, guardianName: 'Mansoor Ali Khan', guardianPhone: '0300-4455101', address: 'Johar Town, Lahore' },
  { name: 'Fatima Zahra', rollNo: '9-02', system: 'PACTA', classLevel: '9th', group: 'Matric Science (Biology)', monthlyFee: 5500, guardianName: 'Shafiq-ur-Rehman', guardianPhone: '0321-4455102', address: 'Model Town, Lahore' },
  { name: 'Bilal Hussain', rollNo: '9-03', system: 'PACTA', classLevel: '9th', group: 'Matric Science (Computer)', monthlyFee: 5500, guardianName: 'Altaf Hussain', guardianPhone: '0301-4455103', address: 'Samanabad, Lahore' },
  { name: 'Hira Iqbal', rollNo: '9-04', system: 'PACTA', classLevel: '9th', group: 'Matric Science (Computer)', monthlyFee: 5500, guardianName: 'Javaid Iqbal', guardianPhone: '0333-4455104', address: 'Gulshan Ravi, Lahore' },
  { name: 'Usama Yousaf', rollNo: '9-05', system: 'FEDERAL', classLevel: '9th', group: 'Matric Science (Biology)', monthlyFee: 5500, guardianName: 'Yousaf Saleem', guardianPhone: '0345-4455105', address: 'Sector G-11, Islamabad' },
  { name: 'Sanaullah Butt', rollNo: '9-06', system: 'FEDERAL', classLevel: '9th', group: 'Matric Science (Computer)', monthlyFee: 5500, guardianName: 'Nasir Butt', guardianPhone: '0332-4455106', address: 'Satellite Town, Rawalpindi' },
  { name: 'Mahnoor Anwar', rollNo: '9-07', system: 'PACTA', classLevel: '9th', group: 'Matric Arts / Humanities', monthlyFee: 4800, guardianName: 'Anwar-ul-Haq', guardianPhone: '0304-4455107', address: 'Ichhra, Lahore' },
  // 10th (6)
  { name: 'Usman Haider', rollNo: '10-01', system: 'PACTA', classLevel: '10th', group: 'Matric Science (Biology)', monthlyFee: 6000, guardianName: 'Haider Abbas', guardianPhone: '0300-5566201', address: 'Township, Lahore' },
  { name: 'Areeba Tanveer', rollNo: '10-02', system: 'PACTA', classLevel: '10th', group: 'Matric Science (Biology)', monthlyFee: 6000, guardianName: 'Tanveer Ahmed', guardianPhone: '0322-5566202', address: 'Wapda Town, Lahore' },
  { name: 'Fahad Mustafa', rollNo: '10-03', system: 'PACTA', classLevel: '10th', group: 'Matric Science (Computer)', monthlyFee: 6000, guardianName: 'Mustafa Kamal', guardianPhone: '0302-5566203', address: 'Valancia Town, Lahore' },
  { name: 'Laiba Zafar', rollNo: '10-04', system: 'FEDERAL', classLevel: '10th', group: 'Matric Science (Computer)', monthlyFee: 6000, guardianName: 'Zafarullah Khan', guardianPhone: '0331-5566204', address: 'Sector F-11, Islamabad' },
  { name: 'Taimoor Bajwa', rollNo: '10-05', system: 'FEDERAL', classLevel: '10th', group: 'Matric Science (Biology)', monthlyFee: 6000, guardianName: 'Arshad Bajwa', guardianPhone: '0345-5566205', address: 'Bahria Phase 7, Rwp' },
  { name: 'Sadia Afzal', rollNo: '10-06', system: 'PACTA', classLevel: '10th', group: 'Matric Arts / Humanities', monthlyFee: 5000, guardianName: 'Afzal Chishti', guardianPhone: '0305-5566206', address: 'Baghbanpura, Lahore' },
  // 11th (1st Year) (6)
  { name: 'Zain-ul-Abidin', rollNo: '11-01', system: 'PACTA', classLevel: '11th (1st Year)', group: 'FSc Pre-Medical', monthlyFee: 7500, guardianName: 'Abid Hussain', guardianPhone: '0300-6677301', address: 'Gulberg II, Lahore' },
  { name: 'Nimra Sajjad', rollNo: '11-02', system: 'PACTA', classLevel: '11th (1st Year)', group: 'FSc Pre-Medical', monthlyFee: 7500, guardianName: 'Sajjad Haider', guardianPhone: '0321-6677302', address: 'DHA Phase 3, Lahore' },
  { name: 'Hamid Raza', rollNo: '11-03', system: 'PACTA', classLevel: '11th (1st Year)', group: 'FSc Pre-Engineering', monthlyFee: 7500, guardianName: 'Ghulam Rasool', guardianPhone: '0301-6677303', address: 'Madina Town, Faisalabad' },
  { name: 'Ahsan Javed', rollNo: '11-04', system: 'PACTA', classLevel: '11th (1st Year)', group: 'ICS (Physics)', monthlyFee: 7000, guardianName: 'Javed Iqbal', guardianPhone: '0333-6677304', address: 'Iqbal Town, Lahore' },
  { name: 'Kiran Shahzadi', rollNo: '11-05', system: 'FEDERAL', classLevel: '11th (1st Year)', group: 'ICS (Statistics)', monthlyFee: 7000, guardianName: 'Bashir Ahmad', guardianPhone: '0345-6677305', address: 'Sector G-10, Islamabad' },
  { name: 'Salman Sheikh', rollNo: '11-06', system: 'PACTA', classLevel: '11th (1st Year)', group: 'I.Com', monthlyFee: 6500, guardianName: 'Nadeem Sheikh', guardianPhone: '0324-6677306', address: 'Bosan Road, Multan' },
  // 12th (2nd Year) (5)
  { name: 'Momina Waheed', rollNo: '12-01', system: 'PACTA', classLevel: '12th (2nd Year)', group: 'FSc Pre-Medical', monthlyFee: 8000, guardianName: 'Abdul Waheed', guardianPhone: '0300-7788401', address: 'Model Town, Lahore' },
  { name: 'Haris Mahmood', rollNo: '12-02', system: 'PACTA', classLevel: '12th (2nd Year)', group: 'FSc Pre-Engineering', monthlyFee: 8000, guardianName: 'Mahmood-ul-Hasan', guardianPhone: '0321-7788402', address: 'Cantt, Lahore' },
  { name: 'Huzaifa Tariq', rollNo: '12-03', system: 'FEDERAL', classLevel: '12th (2nd Year)', group: 'ICS (Physics)', monthlyFee: 7500, guardianName: 'Tariq Aziz', guardianPhone: '0332-7788403', address: 'Sector E-11, Islamabad' },
  { name: 'Waleed Akram', rollNo: '12-04', system: 'PACTA', classLevel: '12th (2nd Year)', group: 'I.Com', monthlyFee: 6800, guardianName: 'Muhammad Akram', guardianPhone: '0303-7788404', address: 'Jinnah Colony, Faisalabad' },
  { name: 'Zoya Shakeel', rollNo: '12-05', system: 'PACTA', classLevel: '12th (2nd Year)', group: 'FA (Arts)', monthlyFee: 6200, guardianName: 'Shakeel Ahmed', guardianPhone: '0334-7788405', address: 'Sialkot Road, Gujranwala' },
  // Cambridge O / A-Level (5)
  { name: 'Rayan Mansoor', rollNo: 'OL1-01', system: 'CAMBRIDGE', classLevel: 'O-Level Year 1', group: 'Sciences (Bio/Chem/Phy)', monthlyFee: 9500, guardianName: 'Mansoor Qureshi', guardianPhone: '0300-8899501', address: 'DHA Phase 5, Lahore' },
  { name: 'Alishba Rehman', rollNo: 'OL2-01', system: 'CAMBRIDGE', classLevel: 'O-Level Year 2', group: 'Computer Science', monthlyFee: 10000, guardianName: 'Rehmanullah', guardianPhone: '0321-8899502', address: 'Clifton Block 5, Karachi' },
  { name: 'Danyal Faraz', rollNo: 'OL3-01', system: 'CAMBRIDGE', classLevel: 'O-Level Year 3', group: 'Commerce / Business', monthlyFee: 10500, guardianName: 'Faraz Siddiqui', guardianPhone: '0333-8899503', address: 'Sector F-7, Islamabad' },
  { name: 'Inaya Sohail', rollNo: 'AS-01', system: 'CAMBRIDGE', classLevel: 'AS-Level', group: 'Sciences (Bio/Chem/Phy)', monthlyFee: 12000, guardianName: 'Sohail Mirza', guardianPhone: '0345-8899504', address: 'Gulberg III, Lahore' },
  { name: 'Mikail Asad', rollNo: 'A2-01', system: 'CAMBRIDGE', classLevel: 'A2-Level', group: 'Computer Science', monthlyFee: 12500, guardianName: 'Asad Raza', guardianPhone: '0301-8899505', address: 'DHA Phase 6, Karachi' },
];

export function isDemoStudentId(id: string): boolean {
  return id.startsWith(DEMO_STUDENT_PREFIX);
}

export function buildDemoStudents(): Student[] {
  const baseTime = Date.now() - 86_400_000;
  const today = getTodayISO();
  return SPECS.map((spec, idx) => ({
    id: `${DEMO_STUDENT_PREFIX}${String(idx + 1).padStart(2, '0')}`,
    name: spec.name,
    rollNo: spec.rollNo,
    system: spec.system,
    classLevel: spec.classLevel,
    group: spec.group,
    monthlyFee: spec.monthlyFee,
    address: spec.address,
    guardianName: spec.guardianName,
    guardianPhone: spec.guardianPhone,
    photoDataUrl: '',
    admissionDate: today,
    createdAt: baseTime + idx * 1000,
  }));
}
